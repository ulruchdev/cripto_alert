package com.example.cryptoalert.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration OpenAPI / Swagger pour la documentation de l'API.
 *
 * <p>Accès à la documentation interactive : {@code http://localhost:8080/swagger-ui.html}
 * ou {@code http://localhost:8080/swagger-ui/index.html}</p>
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cryptoAlertOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Crypto Alert Service API")
                        .description("""
                                API REST du service de comparaison de prix crypto/actions avec alertes Telegram.

                                **Architecture** : DDD + Spring Modulith

                                **Modules** :
                                - `tracker` : récupération et cache des prix via CoinGecko / Alpha Vantage
                                - `notification` : gestion des alertes et envoi via Telegram

                                **Fonctionnalités principales** :
                                - Consultation de prix unitaire ou en batch (avec cache Redis)
                                - Création / suppression d'alertes de prix
                                - Vérification automatique périodique et notification Telegram
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Équipe Crypto Alert")
                                .email("contact@example.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")));
    }
}
