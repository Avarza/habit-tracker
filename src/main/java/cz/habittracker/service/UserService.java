package cz.habittracker.service;

import cz.habittracker.domain.User;
import cz.habittracker.exception.BusinessRuleException;
import cz.habittracker.exception.ResourceNotFoundException;
import cz.habittracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User createUser(String username, String email) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("User with email '" + email + "' already exists.");
        }
        return userRepository.save(new User(username, email));
    }

    @Transactional(readOnly = true)
    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User " + userId + " was not found."));
    }

    @Transactional(readOnly = true)
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
}
