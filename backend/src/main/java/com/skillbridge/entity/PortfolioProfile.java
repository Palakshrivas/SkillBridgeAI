package com.skillbridge.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "portfolio_profiles")
@Getter
@Setter
@NoArgsConstructor
public class PortfolioProfile extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false, unique = true)
    private StudentProfile studentProfile;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(length = 200)
    private String headline;

    @Column(columnDefinition = "TEXT")
    private String about;

    @Column(name = "github_username", length = 120)
    private String githubUsername;

    @Column(name = "linkedin_url", length = 300)
    private String linkedinUrl;

    @Column(name = "public_visible", nullable = false)
    private boolean publicVisible = false;

    @Column(name = "show_email", nullable = false)
    private boolean showEmail = false;

    @Column(name = "show_projects", nullable = false)
    private boolean showProjects = true;

    @Column(name = "show_scores", nullable = false)
    private boolean showScores = true;
}
