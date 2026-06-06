package com.example.cryptoalert.tracker;

import com.example.cryptoalert.LauncherApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Vérifie l'intégrité de l'architecture Spring Modulith.
 * Ce test échoue si un module accède illégalement aux internals d'un autre.
 */
class ModularityTest {

    ApplicationModules modules = ApplicationModules.of(LauncherApplication.class);

    @Test
    void verifiesModuleStructure() {
        modules.verify();
    }

    @Test
    void writesDocumentationSnippets() {
        new Documenter(modules)
                .writeModulesAsPlantUml()
                .writeIndividualModulesAsPlantUml();
    }
}
