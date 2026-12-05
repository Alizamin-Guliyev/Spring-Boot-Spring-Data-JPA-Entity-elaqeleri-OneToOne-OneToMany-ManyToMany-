package az.iktex.organization.structure.testders.mapper;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.response.AccountResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

import java.util.List;

// Hesab yalnız AuthService-də yaradılır (şifrə hash-lənir, rol USER), ona görə toEntity yoxdur
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface AccountMapper {

    AccountResponse toResponse(Account account);

    List<AccountResponse> toResponseList(List<Account> accounts);
}
