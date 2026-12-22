package com.suvadhari.adminapi.controller;

import java.util.List;

import com.suvadhari.adminapi.dto.response.AccountSummary;
import com.suvadhari.adminapi.service.AccountService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Account administration, ADMIN only (SecurityConfig). Accounts are created through sign-up. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AccountService accounts;

    public UserController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    public List<AccountSummary> list() {
        return accounts.listAccounts().stream().map(AccountSummary::from).toList();
    }
}
