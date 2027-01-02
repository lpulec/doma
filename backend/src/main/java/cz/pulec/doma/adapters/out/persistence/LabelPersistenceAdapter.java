package cz.pulec.doma.adapters.out.persistence;

import cz.pulec.doma.application.ports.out.LabelPort;
import cz.pulec.doma.domain.model.RecipeDetails;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LabelPersistenceAdapter implements LabelPort {

	@NonNull
	private final LabelRepository repository;

	@Override
	public List<String> store(@NonNull UUID householdId, @NonNull List<String> names) {
		names.forEach(name -> repository.insertIfMissing(
				UUID.randomUUID(), householdId, name, RecipeDetails.labelKey(name)));
		var keys = names.stream().map(RecipeDetails::labelKey).toList();
		var stored = repository.findByHouseholdIdAndNameKeyIn(householdId, keys).stream()
				.collect(Collectors.toMap(LabelEntity::getNameKey, LabelEntity::getName));
		// The stored spelling of every label, in the order in which they came.
		return names.stream().map(name -> stored.get(RecipeDetails.labelKey(name))).toList();
	}

	@Override
	public List<String> findNames(@NonNull UUID householdId) {
		return repository.findByHouseholdIdOrderByName(householdId).stream().map(LabelEntity::getName).toList();
	}

}
