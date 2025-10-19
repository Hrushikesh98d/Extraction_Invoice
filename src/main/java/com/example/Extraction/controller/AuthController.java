package com.example.Extraction.controller;

import com.example.Extraction.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {

  private final UserService userService;

  public AuthController(UserService userService) {
    this.userService = userService;
  }

  @GetMapping("/login")
  public String loginPage() { return "login"; }

  @GetMapping("/register")
  public String registerPage() { return "register"; }

  @PostMapping("/register")
  public String doRegister(
      @RequestParam String fullName,
      @RequestParam String email,
      @RequestParam String password,
      @RequestParam String confirm,
      Model model) {

    if (!password.equals(confirm)) {
      model.addAttribute("error", "Passwords do not match.");
      model.addAttribute("fullName", fullName);
      model.addAttribute("email", email);
      return "register";
    }
    try {
      userService.register(fullName, email, password);
      return "redirect:/login?registered";
    } catch (IllegalArgumentException ex) {
      model.addAttribute("error", ex.getMessage());
      model.addAttribute("fullName", fullName);
      model.addAttribute("email", email);
      return "register";
    }
  }
}
