package cz.pulec.doma.adapters.out.persistence.mapper;

import cz.pulec.doma.adapters.out.persistence.UserAccountEntity;
import cz.pulec.doma.domain.model.UserAccount;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserAccountMapper {

	UserAccount toDomain(UserAccountEntity entity);

	UserAccountEntity toEntity(UserAccount account);

}
