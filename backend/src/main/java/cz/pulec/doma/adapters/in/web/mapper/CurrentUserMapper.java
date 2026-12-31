package cz.pulec.doma.adapters.in.web.mapper;

import cz.pulec.doma.adapters.in.web.api.model.CurrentUser;
import cz.pulec.doma.adapters.in.web.api.model.Membership;
import java.util.List;
import java.util.Optional;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CurrentUserMapper {

	@Mapping(target = "email", source = "account.email")
	@Mapping(target = "memberships", source = "membership")
	CurrentUser toCurrentUser(cz.pulec.doma.domain.model.CurrentUser currentUser);

	Membership toMembership(cz.pulec.doma.domain.model.Membership membership);

	/** The contract has a list, although a user has one membership at most. */
	default List<Membership> toMemberships(Optional<cz.pulec.doma.domain.model.Membership> membership) {
		return membership.map(this::toMembership).stream().toList();
	}

}
