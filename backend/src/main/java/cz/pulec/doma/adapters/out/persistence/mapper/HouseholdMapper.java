package cz.pulec.doma.adapters.out.persistence.mapper;

import cz.pulec.doma.adapters.out.persistence.HouseholdEntity;
import cz.pulec.doma.adapters.out.persistence.MemberEntity;
import cz.pulec.doma.adapters.out.persistence.MembershipRow;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Member;
import cz.pulec.doma.domain.model.Membership;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface HouseholdMapper {

	Household toDomain(HouseholdEntity entity);

	Membership toDomain(MembershipRow row);

	@Mapping(target = "version", ignore = true)
	HouseholdEntity toEntity(Household household);

	@Mapping(target = "version", ignore = true)
	MemberEntity toEntity(Member member);

}
