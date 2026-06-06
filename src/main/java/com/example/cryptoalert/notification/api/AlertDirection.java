package com.example.cryptoalert.notification.api;

import io.swagger.v3.oas.annotations.media.Schema;

/** Direction de déclenchement d'une alerte de prix. */
@Schema(description = "Direction de déclenchement d'une alerte de prix")
public enum AlertDirection {

    @Schema(description = "Se déclenche quand le prix dépasse le seuil")
    ABOVE,

    @Schema(description = "Se déclenche quand le prix passe sous le seuil")
    BELOW
}
