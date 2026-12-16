package com.skillbridge.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI skillBridgeOpenApi() {
        final String scheme = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("SkillBridge AI API")
                        .version("1.0.0")
                        .description("""
                                REST API for SkillBridge AI — a practical coding and industry-readiness platform.

                                **Core innovations**
                                1. Skill Gap Analyzer — theory vs. practical scores derived only from real evidence.
                                2. AI Coding Mentor — Explain / Find Bug / Hints / Improve modes (live LLM when configured, otherwise a clearly-labelled deterministic demo engine).
                                3. Real-World Project Engine — project blueprints, milestones, anti-cheat-aware evaluation and feedback loop into skill evidence.

                                **Honesty guarantees**
                                - AI responses carry a `demo` flag. Demo mode is never presented as live AI.
                                - Code is executed only through Judge0. When Judge0 is not configured, code is NOT executed and no practical evidence is recorded.
                                - Project evaluation never claims to have inspected a GitHub repository; it scores milestones, artifacts and notes.
                                - All skill scores are incremental averages of stored evidence.

                                **Authentication** — call `POST /api/auth/login` (or register) and send `Authorization: Bearer <token>`.
                                Demo accounts: `demo.student@skillbridge.ai` / `Demo@1234` (STUDENT) and `admin@skillbridge.ai` / `Admin@1234` (ADMIN).
                                """)
                        .contact(new Contact().name("SkillBridge AI"))
                        .license(new License().name("MIT")))
                .components(new Components().addSecuritySchemes(scheme,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                                .description("JWT issued by /api/auth/login")))
                .addSecurityItem(new SecurityRequirement().addList(scheme));
    }
}
