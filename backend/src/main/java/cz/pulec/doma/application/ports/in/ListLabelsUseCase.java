package cz.pulec.doma.application.ports.in;

import java.util.List;
import java.util.UUID;

public interface ListLabelsUseCase {

	/** The labels offered to the household, sorted by name. */
	List<String> listLabels(UUID userId, UUID householdId);

}
