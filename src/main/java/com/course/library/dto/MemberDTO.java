package com.course.library.dto;

import java.time.LocalDate;

public record MemberDTO(Long id, String memberNo, String fullName, String email, Boolean active,
                        LocalDate registeredOn, Long openLoans) {
}
