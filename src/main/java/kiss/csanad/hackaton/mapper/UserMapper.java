package kiss.csanad.hackaton.mapper;

import kiss.csanad.hackaton.dto.UserDto;
import kiss.csanad.hackaton.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {
    UserDto toDto(User user);

    @Mapping(target = "password", ignore = true)
    @Mapping(target = "invitationToken", ignore = true)
    @Mapping(target = "profile", ignore = true)
    User toEntity(UserDto userDto);
}
