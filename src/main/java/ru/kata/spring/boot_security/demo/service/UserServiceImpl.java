package ru.kata.spring.boot_security.demo.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.kata.spring.boot_security.demo.entity.Role;
import ru.kata.spring.boot_security.demo.entity.User;
import ru.kata.spring.boot_security.demo.repository.RoleRepository;
import ru.kata.spring.boot_security.demo.repository.UserRepository;

import javax.persistence.EntityNotFoundException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserDetailsService, UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository,
                           RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        System.out.println("=== DEBUG: Loading user by email: " + email + " ===");

        User user = userRepository.findByEmailWithRoles(email)
                .orElseThrow(() -> {
                    System.out.println("=== DEBUG: User not found ===");
                    return new UsernameNotFoundException("User not found with email: " + email);
                });

        System.out.println("=== DEBUG: User found: " + user.getEmail() + " ===");
        System.out.println("=== DEBUG: Password in DB: " + user.getPassword() + " ===");
        System.out.println("=== DEBUG: Roles: " + user.getRoles() + " ===");

        return user;
    }

    @Override
    @Transactional
    public User createUser(User user) {
        System.out.println("=== DEBUG UserServiceImpl: Creating user: " + user.getEmail() + " ===");
        System.out.println("=== DEBUG UserServiceImpl: Password received: " + user.getPassword() + " ===");

        validateUserCreation(user);

        if (user.getRoles() == null || user.getRoles().isEmpty()) {
            Role userRole = roleRepository.findByName("ROLE_USER")
                    .orElseThrow(() -> new IllegalStateException("Default role ROLE_USER not found"));
            user.setRoles(Collections.singleton(userRole));
        }

        User savedUser = userRepository.save(user);
        System.out.println("=== DEBUG UserServiceImpl: User saved with ID: " + savedUser.getId() + " ===");

        return savedUser;
    }

    @Override
    @Transactional
    public User createUserWithRoles(User user, List<String> roles) {
        validateUserCreation(user);

        if (roles != null && !roles.isEmpty()) {
            Set<Role> userRoles = new HashSet<>();
            for (String roleName : roles) {
                Role role = roleRepository.findByName("ROLE_" + roleName)
                        .orElseThrow(() -> new IllegalArgumentException("Role not found: " + roleName));
                userRoles.add(role);
            }
            user.setRoles(userRoles);
        } else {
            Role userRole = roleRepository.findByName("ROLE_USER")
                    .orElseThrow(() -> new IllegalStateException("Default role ROLE_USER not found"));
            user.setRoles(Collections.singleton(userRole));
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userRepository.save(user);
    }

    @Override
    @Transactional
    public void updateUser(User user) {
        User existingUser = findUserById(user.getId());
        validateUserUpdate(user, existingUser);

        existingUser.setFirstName(user.getFirstName());
        existingUser.setLastName(user.getLastName());
        existingUser.setAge(user.getAge());
        existingUser.setEmail(user.getEmail());

        if (user.getPassword() != null && !user.getPassword().isBlank() &&
                !passwordEncoder.matches(user.getPassword(), existingUser.getPassword())) {
            existingUser.setPassword(passwordEncoder.encode(user.getPassword()));
        }

        if (user.getRoles() != null && !user.getRoles().isEmpty()) {
            existingUser.setRoles(user.getRoles());
        }

        userRepository.save(existingUser);
    }

    @Override
    @Transactional
    public void updateUserWithRoles(User user, String password, List<String> roles) {
        User existingUser = findUserById(user.getId());
        validateUserUpdate(user, existingUser);

        existingUser.setFirstName(user.getFirstName());
        existingUser.setLastName(user.getLastName());
        existingUser.setAge(user.getAge());
        existingUser.setEmail(user.getEmail());

        if (password != null && !password.isBlank() &&
                !passwordEncoder.matches(password, existingUser.getPassword())) {
            existingUser.setPassword(passwordEncoder.encode(password));
        }

        if (roles != null && !roles.isEmpty()) {
            Set<Role> userRoles = new HashSet<>();
            for (String roleName : roles) {
                Role role = roleRepository.findByName("ROLE_" + roleName)
                        .orElseThrow(() -> new IllegalArgumentException("Role not found: " + roleName));
                userRoles.add(role);
            }
            existingUser.setRoles(userRoles);
        }

        userRepository.save(existingUser);
    }

    @Override
    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    @Override
    public User findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + id));
    }

    @Override
    public User findUserByEmail(String email) {
        return userRepository.findByEmailWithRoles(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found with email: " + email));
    }

    @Override
    public boolean existsUserByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        User user = findUserById(id);
        user.getRoles().clear();
        userRepository.deleteById(id);
    }

    private void validateUserCreation(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("User with email " + user.getEmail() + " already exists");
        }

        if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }
    }

    private void validateUserUpdate(User user, User existingUser) {
        if (!existingUser.getEmail().equals(user.getEmail()) &&
                userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("Email " + user.getEmail() + " is already taken");
        }
    }

    @Override
    public List<User> findUsersByRole(String roleName) {
        return userRepository.findAll().stream()
                .filter(user -> user.getRoles().stream()
                        .anyMatch(role -> role.getName().equals(roleName)))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void updateUserWithRoles(Long id, String firstName, String lastName, int age,
                                    String email, String password, List<String> roles) {
        User existingUser = findUserById(id);
        existingUser.setFirstName(firstName);
        existingUser.setLastName(lastName);
        existingUser.setAge(age);
        existingUser.setEmail(email);

        updateUserWithRoles(existingUser, password, roles);
    }
}