package com.kimangaVictor.controller;

import com.kimangaVictor.dto.response.GithubRepoResponse;
import com.kimangaVictor.dto.response.GithubStatsResponse;
import com.kimangaVictor.service.GithubService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/github")
@RequiredArgsConstructor
public class GithubController {

    /** Upstream data is already cached for an hour server side; five minutes client side is safe. */
    private static final CacheControl GITHUB_CACHE_CONTROL = CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic();

    private final GithubService githubService;

    @GetMapping("/repos")
    public ResponseEntity<List<GithubRepoResponse>> repos() {
        return ResponseEntity.ok().cacheControl(GITHUB_CACHE_CONTROL).body(githubService.repos());
    }

    @GetMapping("/stats")
    public ResponseEntity<GithubStatsResponse> stats() {
        return ResponseEntity.ok().cacheControl(GITHUB_CACHE_CONTROL).body(githubService.stats());
    }
}
