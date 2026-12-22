package com.example.orm.service;

import com.example.orm.entity.Profile;
import com.example.orm.entity.Role;
import com.example.orm.entity.User;
import com.example.orm.exception.ConflictException;
import com.example.orm.exception.NotFoundException;
import com.example.orm.repository.UserRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User createUser(String name, String email, Role role, String bio, String avatarUrl, String phone) {
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("User with email already exists: " + email);
        }
        User user = new User(name, email, role);
        if (bio != null || avatarUrl != null || phone != null) {
            user.setProfile(new Profile(bio, avatarUrl, phone));
        }
        return userRepository.save(user);
    }

    public User getById(Long id) {
        return userRepository.findWithProfileById(id)
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    public List<User> getAll() {
        return userRepository.findAll();
    }
}