package com.journal2.journal.controller;

import com.journal2.journal.entity.User;
import com.journal2.journal.repository.UserRepository;
import com.journal2.journal.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @PutMapping
    public ResponseEntity<User> updateUser(@RequestBody User user) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userName = authentication.getName();
        Optional<User> existingUser = userService.findByUserName(userName);
        if (existingUser.isPresent()) {
            User userInDb = existingUser.get();
            if (user.getPassword() != null && !user.getPassword().isEmpty()) {
                userInDb.setPassword(user.getPassword());
                userService.saveNewUser(userInDb);
                return ResponseEntity.ok(userInDb);
            }
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping
    public ResponseEntity<User> deleteUser(@RequestBody User user) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userName = authentication.getName();
        Optional<User> existingUser = userService.findByUserName(userName);
        if (existingUser.isPresent()) {
            userRepository.deleteByUserName(existingUser.get().getUserName());
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }
}
