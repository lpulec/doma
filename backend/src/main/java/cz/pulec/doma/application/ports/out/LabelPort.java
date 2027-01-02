package cz.pulec.doma.application.ports.out;

import java.util.List;
import java.util.UUID;

public interface LabelPort {

	/** Stores the labels the household does not have yet and returns all of them as they are stored. */
	List<String> store(UUID householdId, List<String> names);

	/** Sorted by name. */
	List<String> findNames(UUID householdId);

}
