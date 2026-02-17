package kiss.csanad.hackaton.mapper;

import kiss.csanad.hackaton.dto.VacationRequestDto;
import kiss.csanad.hackaton.entity.VacationRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface VacationRequestMapper {

    @Mapping(source = "user.id", target = "userId")
    VacationRequestDto toDto(VacationRequest vacationRequest);

    @Mapping(source = "userId", target = "user.id")
    VacationRequest toEntity(VacationRequestDto vacationRequestDto);
}
