package com.tomato.dispatch_engine.user;

import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class UserService {

    private UserRepository userRepository;

    private UserResponse toResponse(User user)
    {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),user.getCreatedAt());
    }

    public UserService(UserRepository userRepository)
    {
        this.userRepository = userRepository;
    }

    public UserResponse getUserById(UUID id)
    {
        User response = userRepository.findById(id).orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"No User Found with this id"));

        return toResponse(response);
    }

    public UserResponse getUserByEmail(String email)
    {
        User user = userRepository.findByEmail(email).orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND,"No User Found with this email"));
        return toResponse(user);
    }
}
