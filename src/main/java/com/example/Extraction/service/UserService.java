package com.example.Extraction.service;

import com.example.Extraction.model.AppUser;
import com.example.Extraction.repo.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService implements UserDetailsService {

  private final UserRepository users;
  private final PasswordEncoder encoder;

  public UserService(UserRepository users, PasswordEncoder encoder) {
    this.users = users;
    this.encoder = encoder;
  }

  @Transactional
  public AppUser register(String fullName, String email, String rawPassword) {
    if (users.existsByEmail(email.toLowerCase().trim())) {
      throw new IllegalArgumentException("Email already registered.");
    }
    AppUser u = new AppUser();
    u.setFullName(fullName);
    u.setEmail(email.toLowerCase().trim());
    u.setPasswordHash(encoder.encode(rawPassword));
    return users.save(u);
  }

  @Override
  public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
    AppUser u = users.findByEmail(email.toLowerCase().trim())
        .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    return User.withUsername(u.getEmail())
        .password(u.getPasswordHash())
        .authorities(new SimpleGrantedAuthority(u.getRole()))
        .build();
  }
}
