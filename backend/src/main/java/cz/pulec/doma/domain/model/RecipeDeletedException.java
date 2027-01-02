package cz.pulec.doma.domain.model;

/** A chosen recipe was deleted while what chose it was being saved. */
public class RecipeDeletedException extends RuntimeException {

	public RecipeDeletedException(Throwable cause) {
		super("A chosen recipe has been deleted in the meantime.", cause);
	}

}
