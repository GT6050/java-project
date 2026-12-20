package com.tu.fitnessbooking.validation;

import java.time.LocalDateTime;

public interface SessionTimeRange {

    LocalDateTime startsAt();

    LocalDateTime endsAt();

}
