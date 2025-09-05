package com.journal2.journal.controller;

import com.journal2.journal.entity.JournalEntry;
import com.journal2.journal.entity.User;
import com.journal2.journal.service.JournalEntryService;
import com.journal2.journal.service.UserService;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/journal")
public class JournalEntryController {

    @Autowired
    private JournalEntryService journalEntryService;

    @Autowired
    private UserService userService;

    @GetMapping
    public ResponseEntity<List<JournalEntry>> getAllJournalEntriesOfUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userName = authentication.getName();
        Optional<User> user = userService.findByUserName(userName);
        if (user.isPresent()) {
            List<JournalEntry> journalEntries = user.get().getJournalEntries();
            if (journalEntries != null && !journalEntries.isEmpty()) {
                return ResponseEntity.ok(journalEntries);
            }
        }
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    public ResponseEntity<JournalEntry> createEntry(@RequestBody JournalEntry myEntry) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String userName = authentication.getName();
            myEntry.setDate(LocalDateTime.now());
            journalEntryService.saveEntry(myEntry);
            Optional<User> user = userService.findByUserName(userName);
            if (user.isPresent()) {
                User existingUser = user.get();
                existingUser.getJournalEntries().add(myEntry);
                userService.saveUser(existingUser);
                URI location = URI.create("/journal/id/" + myEntry.getId());
                return ResponseEntity.created(location).body(myEntry);
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("id/{myId}")
    public ResponseEntity<?> getJournalEntryById(@PathVariable String myId) {
        ObjectId objectId;
        try {
            objectId = new ObjectId(myId);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid ID format");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userName = authentication.getName();
        Optional<User> optionalUser = userService.findByUserName(userName);
        if (optionalUser.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
        User user = optionalUser.get();
        Optional<JournalEntry> journalEntry = user.getJournalEntries().stream()
                .filter(entry -> entry.getId().equals(objectId))
                .findFirst();
        if (journalEntry.isPresent()) {
            return ResponseEntity.ok(journalEntry.get());
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Journal entry not found");
    }


    @DeleteMapping("id/{myId}")
    public ResponseEntity<?> deleteJournalEntryById(@PathVariable ObjectId myId) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String username = authentication.getName();
            Optional<User> existingUser = userService.findByUserName(username);
            if (existingUser.isPresent()) {
                User user = existingUser.get();
                boolean removed = user.getJournalEntries().removeIf(entry -> entry.getId().equals(myId));
                if (removed) {
                    userService.saveUser(user);
                    journalEntryService.deleteById(myId);
                    return ResponseEntity.noContent().build();
                }
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("id/{myId}")
    public ResponseEntity<?> updateJournalById(@PathVariable String myId, @RequestBody JournalEntry myEntry) {
        try {
            ObjectId objectId = new ObjectId(myId);
            String userName = SecurityContextHolder.getContext().getAuthentication().getName();
            Optional<User> existingUser = userService.findByUserName(userName);
            if (existingUser.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
            }
            User user = existingUser.get();
            boolean entryExistsForUser = user.getJournalEntries()
                    .stream()
                    .anyMatch(entry -> entry.getId().equals(objectId));
            if (!entryExistsForUser) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Journal entry not found for user");
            }
            Optional<JournalEntry> optionalEntry = journalEntryService.findById(objectId);
            if (optionalEntry.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Journal entry not found");
            }
            JournalEntry existingEntry = optionalEntry.get();
            if (myEntry.getTitle() != null && !myEntry.getTitle().isEmpty()) {
                existingEntry.setTitle(myEntry.getTitle());
            }
            if (myEntry.getContent() != null && !myEntry.getContent().isEmpty()) {
                existingEntry.setContent(myEntry.getContent());
            }
            existingEntry.setDate(LocalDateTime.now());
            journalEntryService.saveEntry(existingEntry);
            return ResponseEntity.ok(existingEntry);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid ID format");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An error occurred while updating the journal entry");
        }
    }

}
