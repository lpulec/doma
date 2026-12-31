package cz.pulec.doma.adapters.in.web.mapper;

import cz.pulec.doma.adapters.in.web.api.model.Household;
import cz.pulec.doma.adapters.in.web.api.model.Member;
import cz.pulec.doma.adapters.in.web.api.model.MemberRequest;
import cz.pulec.doma.domain.model.MemberDetails;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface HouseholdWebMapper {

	Household toResponse(cz.pulec.doma.domain.model.Household household);

	Member toResponse(cz.pulec.doma.domain.model.Member member);

	MemberDetails toDomain(MemberRequest request);

}
