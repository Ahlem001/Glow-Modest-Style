
package com.glowmodest.profile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profiles")
@Tag(name = "Profiles", description = "Gestion des profils et préférences utilisateurs")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    @Operation(summary = "Lister tous les profils", description = "Retourne la liste complète de tous les profils enregistrés.")
    public List<Profile> getAllProfiles() {
        return profileService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un profil", description = "Retourne les détails d'un profil à partir de son identifiant.")
    public Profile getProfile(@PathVariable Long id) {
        return profileService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Créer un profil", description = "Enregistre un nouveau profil avec ses préférences et son budget.")
    public ResponseEntity<Profile> createProfile(@Valid @RequestBody Profile profile) {
        Profile created = profileService.create(profile);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un profil", description = "Met à jour les informations et préférences d'un profil existant.")
    public Profile updateProfile(@PathVariable Long id, @Valid @RequestBody Profile profile) {
        return profileService.update(id, profile);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un profil", description = "Supprime définitivement un profil.")
    public ResponseEntity<Void> deleteProfile(@PathVariable Long id) {
        profileService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
