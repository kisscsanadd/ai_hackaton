package kiss.csanad.hackaton.mapper;

import kiss.csanad.hackaton.dto.UserProfileDto;
import kiss.csanad.hackaton.entity.UserProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserProfileMapper {

    @Mapping(source = "startDate", target = "firstWorkDayOfYear")
    @Mapping(source = "childrenCount", target = "numberOfChildren")
    @Mapping(source = "disabledChildrenCount", target = "childrenWithDisability")
    UserProfileDto toDto(UserProfile userProfile);

    @Mapping(source = "firstWorkDayOfYear", target = "startDate")
    @Mapping(source = "numberOfChildren", target = "childrenCount")
    @Mapping(source = "childrenWithDisability", target = "disabledChildrenCount")
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "personalDisability", ignore = true)
    @Mapping(target = "hazardousWork", ignore = true)
    UserProfile toEntity(UserProfileDto userProfileDto);
}
