package net.coreprotect.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import org.junit.jupiter.api.Test;

class BuildMetadataPackagingTest {
    @Test
    void filteredResourcesContainMatchingNonEmptyBuildBranch() throws Exception {
        ClassLoader loader = BuildMetadataPackagingTest.class.getClassLoader();
        Properties properties = new Properties();
        try (InputStream input = loader.getResourceAsStream("coreprotect-build.properties")) {
            assertNotNull(input, "Build metadata resource is missing");
            properties.load(input);
        }
        String branch = properties.getProperty("coreprotect.branch");
        assertNotNull(branch);
        branch = branch.trim();
        assertFalse(branch.isEmpty(), "A build with an empty branch cannot start");
        assertFalse(branch.contains("${"), "Maven did not filter the build branch");
        BuildMetadata metadata = BuildMetadata.fromProperties(properties);
        assertTrue(metadata.isMetadataValid(), metadata.getValidationError());
        assertFalse(metadata.getEditionBranch().isEmpty(), "A build with an empty normalized branch cannot start");

        try (InputStream input = loader.getResourceAsStream("plugin.yml")) {
            assertNotNull(input, "Plugin descriptor is missing");
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String descriptorBranch = reader.lines().filter(line -> line.startsWith("branch:"))
                        .map(line -> line.substring("branch:".length()).trim()).findFirst().orElse(null);
                assertEquals(branch, descriptorBranch, "Build metadata and plugin descriptor have different branches");
            }
        }
    }
}
