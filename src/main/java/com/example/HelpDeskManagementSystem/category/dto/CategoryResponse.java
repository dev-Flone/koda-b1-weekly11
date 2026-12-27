package com.example.HelpDeskManagementSystem.category.dto;

public record CategoryResponse(

                Long id,
                String code,
                String name,
                String description,
                Long supportTeamId,
                String supportTeamName

) {

}
