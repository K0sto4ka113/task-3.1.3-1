package ru.kata.spring.boot_security.demo.service;

import ru.kata.spring.boot_security.demo.entity.User;
import java.util.List;

public interface UserService {
        List<User> findAllUsers();
        List<User> findUsersByRole(String roleName);
        User findUserById(Long id);
        User findUserByEmail(String email);
        boolean existsUserByEmail(String email);
        User createUser(User user);
        User createUserWithRoles(User user, List<String> roles);
        void updateUser(User user);
        void updateUserWithRoles(User user, String password, List<String> roles);
        void updateUserWithRoles(Long id, String firstName, String lastName, int age,
                                 String email, String password, List<String> roles);
        void deleteUser(Long id);
}