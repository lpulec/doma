package cz.pulec.doma.adapters.out.persistence;

import cz.pulec.doma.adapters.out.persistence.mapper.ShoppingListMapper;
import cz.pulec.doma.application.ports.out.ItemCheckPort;
import cz.pulec.doma.application.ports.out.ShoppingListPort;
import cz.pulec.doma.domain.model.ConcurrentChangeException;
import cz.pulec.doma.domain.model.ShoppingList;
import cz.pulec.doma.domain.model.ShoppingListSummary;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ShoppingListPersistenceAdapter implements ShoppingListPort, ItemCheckPort {

	@NonNull
	private final ShoppingListRepository repository;
	@NonNull
	private final ShoppingListMapper mapper;

	@Override
	public void save(@NonNull ShoppingList shoppingList) {
		try {
			// A saved list is changed in place, so that its items keep their rows and its version guards it.
			repository.findById(shoppingList.id()).ifPresentOrElse(
					saved -> mapper.updateEntity(shoppingList, saved),
					() -> repository.save(mapper.toEntity(shoppingList)));
			// Flushing reveals a conflict here and not only when the transaction ends.
			repository.flush();
		} catch (OptimisticLockingFailureException e) {
			throw new ConcurrentChangeException(e);
		}
	}

	@Override
	public Optional<ShoppingList> find(@NonNull UUID householdId, @NonNull UUID shoppingListId) {
		return repository.findByIdAndHouseholdId(shoppingListId, householdId).map(mapper::toDomain);
	}

	@Override
	public List<ShoppingListSummary> findSummaries(@NonNull UUID householdId) {
		return repository.findSummaries(householdId).stream().map(mapper::toSummary).toList();
	}

	@Override
	public boolean delete(@NonNull UUID householdId, @NonNull UUID shoppingListId) {
		try {
			var list = repository.findByIdAndHouseholdId(shoppingListId, householdId);
			list.ifPresent(repository::delete);
			repository.flush();
			return list.isPresent();
		} catch (OptimisticLockingFailureException e) {
			throw new ConcurrentChangeException(e);
		}
	}

	@Override
	public boolean setChecked(@NonNull UUID householdId, @NonNull UUID shoppingListId, @NonNull UUID itemId,
			boolean checked) {
		return repository.setChecked(householdId, shoppingListId, itemId, checked) == 1;
	}

	@Override
	public void renameMember(@NonNull UUID householdId, @NonNull UUID userId, @NonNull String name) {
		repository.renameAuthor(householdId, userId, name);
		repository.renameLastEditor(householdId, userId, name);
	}

}
