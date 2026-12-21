package com.example.HelpDeskManagementSystem.ticket;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.category.CategoryEntity;
import com.example.HelpDeskManagementSystem.category.CategoryRepository;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.user.UserEntity;
import com.example.HelpDeskManagementSystem.user.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketService {

    private final TicketRepository ticketRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TicketCsvExporter csvExporter;
    private final TicketMapper mapper;

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "title", "title",
            "priority", "priority",
            "status", "status",
            "ticketNumber", "ticketNumber",
            "createdAt", "createdAt");

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Ticket request cannot be null");
        }

        UserEntity requester = userRepository.findById(request.requesterId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Requester not found with ID: " + request.requesterId()));

        if (!requester.isActive()) {
            throw new IllegalStateException("Inactive user cannot create ticket");
        }

        CategoryEntity category = findCategory(request.categoryId());

        if (!category.isActive() || category.getSupportTeam() == null || !category.getSupportTeam().isActive())
            throw new IllegalStateException("Category or its support team is unavailable");

        TicketEntity ticket = mapper.toEntity(request, requester, category);

        ticket.setTicketNumber(generateTicketNumber());

        return mapper.toResponse(ticketRepository.save(ticket));
    }

    public TicketResponse findById(Long id) {

        return ticketRepository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with ID: " + id));
    }

    public TicketResponse findByReportNumber(String ticketNumber) {

        return ticketRepository.findByTicketNumber(ticketNumber)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with number: " + ticketNumber));
    }

    public List<TicketResponse> findAll() {
        return ticketRepository.findAll()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public TicketResponse updateTicket(Long id, UpdateTicketRequest request) {

        if (request == null)
            throw new IllegalArgumentException("Ticket update request cannot be null");

        TicketEntity ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with ID: " + id));

        CategoryEntity category = findCategory(request.categoryId());

        if (!category.isActive() || category.getSupportTeam() == null || !category.getSupportTeam().isActive())
            throw new IllegalStateException("Category or its support team is unavailable");

        mapper.updateEntity(ticket, request, category);

        return mapper.toResponse(ticketRepository.save(ticket));
    }

    @Transactional
    public void deleteTicket(Long id) {
        if (!ticketRepository.existsById(id))
            throw new ResourceNotFoundException("Ticket not found with ID: " + id);

        ticketRepository.deleteById(id);
    }

    // Database-side searching, filtering and pagination
    public TicketPageResponse searchTickets(TicketSearchRequest request) {

        validateSearchRequest(request);

        Specification<TicketEntity> specification = buildSpecification(request);

        Pageable pageable = buildPageable(request);

        Page<TicketEntity> ticketPage = ticketRepository.findAll(specification, pageable);

        List<TicketResponse> items = ticketPage.getContent()
                .stream()
                .map(mapper::toResponse)
                .toList();

        return new TicketPageResponse(
                items,
                ticketPage.getNumber(),
                ticketPage.getSize(),
                ticketPage.getTotalElements(),
                ticketPage.getTotalPages(),
                ticketPage.hasNext(),
                ticketPage.hasPrevious());
    }

    // CSV export uses the same filtering and sorting
    public String exportTickets(TicketSearchRequest request) {

        validateSearchRequest(request);

        Specification<TicketEntity> specification = buildSpecification(request);

        Sort sort = buildSort(request);

        List<TicketEntity> tickets = ticketRepository.findAll(specification, sort);

        log.info("Exporting {} tickets to CSV", tickets.size());

        return csvExporter.export(tickets);
    }

    // Helper
    private Specification<TicketEntity> buildSpecification(TicketSearchRequest request) {

        return Specification.allOf(
                TicketSpecification.search(request.search()),
                TicketSpecification.hasCategory(request.categoryId()),
                TicketSpecification.hasType(request.ticketType()),
                TicketSpecification.hasPriority(request.priority()),
                TicketSpecification.hasStatus(request.status()),
                TicketSpecification.hasSupportTeam(request.supportTeamId()),
                TicketSpecification.hasAssignee(request.assigneeId()),
                TicketSpecification.createFrom(request.createdFrom()),
                TicketSpecification.createTo(request.createdTo()));
    }

    private Pageable buildPageable(TicketSearchRequest request) {

        return PageRequest.of(
                request.page() == null ? 0 : request.page(),
                request.size() == null ? 10 : request.size(),
                buildSort(request));
    }

    private Sort buildSort(TicketSearchRequest request) {

        String requestedField = request.sortBy() == null ? "createdAt" : request.sortBy();

        String entityField = SORT_FIELDS.get(requestedField);

        if (entityField == null)
            throw new IllegalArgumentException("Unsupported sort field: " + requestedField);

        String direction = request.direction() == null ? "DESC" : request.direction().toUpperCase(Locale.ROOT);

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException("Direction must be ASC or DESC");
        }

        return Sort.by(sortDirection, entityField).and(Sort.by(Sort.Direction.ASC, "id"));
    }

    private void validateSearchRequest(TicketSearchRequest request) {

        if (request == null)
            throw new IllegalArgumentException("Ticket search request cannot be null");

        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? 10 : request.size();

        if (page < 0)
            throw new IllegalArgumentException("Page cannot be negative");

        if (size < 1 || size > 100)
            throw new IllegalArgumentException("Size must be between 1 and 100");

        if (request.createdFrom() != null && request.createdTo() != null
                && request.createdFrom().isAfter(request.createdTo()))
            throw new IllegalArgumentException("createdFrom cannot be after createdTo");

        // Validate sort field and direction
        buildSort(request);
    }

    private String generateTicketNumber() {

        String ticketNumber;

        do {
            ticketNumber = "TKT-" + UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 8)
                    .toUpperCase(Locale.ROOT);
        } while (ticketRepository.existsByTicketNumber(ticketNumber));

        return ticketNumber;
    }

    private CategoryEntity findCategory(Long categoryId) {

        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with ID: " + categoryId));
    }
}
