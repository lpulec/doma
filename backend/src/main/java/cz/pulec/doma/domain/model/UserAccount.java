package cz.pulec.doma.domain.model;

import java.util.UUID;

/** An account in Doma. The Google subject is the permanent ID of the Google account it belongs to. */
public record UserAccount(UUID id, String email, String googleSubject) {
}
