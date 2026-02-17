package kiss.csanad.hackaton.mapper;

import kiss.csanad.hackaton.dto.PublicHolidayDto;
import kiss.csanad.hackaton.entity.PublicHoliday;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PublicHolidayMapper {
    PublicHolidayDto toDto(PublicHoliday publicHoliday);
    PublicHoliday toEntity(PublicHolidayDto publicHolidayDto);
}
