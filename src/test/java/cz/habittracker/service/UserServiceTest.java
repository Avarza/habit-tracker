package cz.habittracker.service;

import cz.habittracker.domain.User;
import cz.habittracker.exception.BusinessRuleException;
import cz.habittracker.exception.ResourceNotFoundException;
import cz.habittracker.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("createUser saves new user when email is unique")
    void createUser_savesUser() {
        when(userRepository.existsByEmailIgnoreCase("jan@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });

        User result = userService.createUser("jan.novak", "jan@example.com");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUsername()).isEqualTo("jan.novak");
        assertThat(result.getEmail()).isEqualTo("jan@example.com");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("createUser rejects duplicate email")
    void createUser_duplicateEmailThrowsException() {
        when(userRepository.existsByEmailIgnoreCase("jan@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser("jan.novak", "jan@example.com"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("getUser returns persisted user")
    void getUser_returnsUser() {
        User user = new User("jan.novak", "jan@example.com");
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        User result = userService.getUser(1L);

        assertThat(result.getEmail()).isEqualTo("jan@example.com");
    }

    @Test
    @DisplayName("getUser throws when user is missing")
    void getUser_missingUserThrowsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUser(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("getAllUsers delegates to repository")
    void getAllUsers_returnsRepositoryResults() {
        when(userRepository.findAll()).thenReturn(List.of(
                new User("jan.novak", "jan@example.com"),
                new User("eva.svobodova", "eva@example.com")
        ));

        assertThat(userService.getAllUsers()).hasSize(2);
    }
}
