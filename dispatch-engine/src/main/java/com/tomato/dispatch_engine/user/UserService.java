package com.tomato.dispatch_engine.user;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class UserService {

    private UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private UserResponse toResponse(User user)
    {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),user.getCreatedAt());
    }

    public UserService(UserRepository userRepository,PasswordEncoder passwordEncoder)
    {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User createUser(String name,String email, String password, Role role)
    {
        User user = new User();

        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);

        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(UUID id)
    {
        User response = userRepository.findById(id).orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"No User Found with this id"));

        return toResponse(response);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email)
    {
        User user = userRepository.findByEmail(email).orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"No User Found with this email"));
        return toResponse(user);
    }
}
