package org.delcom.ifs25028springbootquizmaker.config;

import java.time.Clock;
import java.time.Duration;
import javax.sql.DataSource;
import org.delcom.ifs25028springbootquizmaker.adapter.ai.AiHttpClient;
import org.delcom.ifs25028springbootquizmaker.adapter.ai.JdkAiHttpClient;
import org.delcom.ifs25028springbootquizmaker.adapter.ai.OpenAiQuizService;
import org.delcom.ifs25028springbootquizmaker.adapter.document.FileDocumentReader;
import org.delcom.ifs25028springbootquizmaker.adapter.presenter.QuizPresenter;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.JdbcAttemptRepository;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.JdbcQuizRepository;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25028springbootquizmaker.adapter.repository.SchemaInitializer;
import org.delcom.ifs25028springbootquizmaker.adapter.storage.FileStorage;
import org.delcom.ifs25028springbootquizmaker.domain.PasswordHasher;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IAttemptRepository;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IQuizAiService;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IQuizRepository;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IUserRepository;
import org.delcom.ifs25028springbootquizmaker.domain.service.DocumentReader;
import org.delcom.ifs25028springbootquizmaker.usecase.AttemptUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.AuthUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizAiUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.QuizUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.SeedDataUseCase;
import org.delcom.ifs25028springbootquizmaker.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


/** Composition root: satu-satunya tempat objek dirakit (bukan new tersebar di view). */
@Configuration
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public PasswordHasher passwordHasher() {
        return new PasswordHasher();
    }

    // ---------- repository (JDBC) ----------

    /** Dibuat pertama kali karena seed admin membutuhkannya; sekalian membuat tabel. */
    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public IQuizRepository quizRepository(DataSource dataSource) {
        return new JdbcQuizRepository(dataSource);
    }

    @Bean
    public IAttemptRepository attemptRepository(DataSource dataSource) {
        return new JdbcAttemptRepository(dataSource);
    }

    // ---------- AI (OpenAI-compatible) ----------

    @Bean
    public AiHttpClient aiHttpClient(@Value("${openai.timeout-seconds}") long timeoutSeconds) {
        return new JdkAiHttpClient(Duration.ofSeconds(timeoutSeconds));
    }

    @Bean
    public IQuizAiService quizAiService(AiHttpClient httpClient,
                                        @Value("${openai.endpoint}") String endpoint,
                                        @Value("${openai.key}") String key,
                                        @Value("${openai.model}") String model) {
        return new OpenAiQuizService(httpClient, endpoint, key, model);
    }

    /** Pembaca teks materi (PDF/PPTX) untuk fitur AI dari materi. */
    @Bean
    public DocumentReader documentReader() {
        return new FileDocumentReader();
    }

    // ---------- use case ----------

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository, PasswordHasher passwordHasher) {
        return new AuthUseCase(userRepository, passwordHasher);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository, PasswordHasher passwordHasher) {
        return new UserUseCase(userRepository, passwordHasher);
    }

    @Bean
    public QuizUseCase quizUseCase(IQuizRepository quizRepository, Clock clock) {
        return new QuizUseCase(quizRepository, clock);
    }

    @Bean
    public AttemptUseCase attemptUseCase(IQuizRepository quizRepository,
                                         IAttemptRepository attemptRepository, Clock clock) {
        return new AttemptUseCase(quizRepository, attemptRepository, clock);
    }

    @Bean
    public SeedDataUseCase seedDataUseCase(QuizUseCase quizUseCase) {
        return new SeedDataUseCase(quizUseCase);
    }

    @Bean
    public QuizAiUseCase quizAiUseCase(IQuizAiService aiService, QuizUseCase quizUseCase,
                                       DocumentReader documentReader) {
        return new QuizAiUseCase(aiService, quizUseCase, documentReader);
    }

    // ---------- adapter lain ----------

    @Bean
    public QuizPresenter quizPresenter() {
        return new QuizPresenter();
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    // ---------- startup ----------

    /** Membuat akun admin dari ROOT_USERNAME / ROOT_PASSWORD bila belum ada, lalu mengisi kuis contoh. */
    @Bean
    public ApplicationRunner seedRootAdmin(AuthUseCase authUseCase, SeedDataUseCase seedDataUseCase,
                                           @Value("${app.root-username}") String rootUsername,
                                           @Value("${app.root-password}") String rootPassword) {
        return args -> seedDataUseCase.seedSampleQuizzes(
                authUseCase.ensureRootAdmin(rootUsername, rootPassword));
    }

    /** Melayani foto profil dan cover dari folder upload di path /uploads/**. */
    @Bean
    public WebMvcConfigurer uploadsResourceMapping(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                registry.addResourceHandler("/uploads/**")
                        .addResourceLocations(fileStorage.getLocation());
            }
        };
    }
}