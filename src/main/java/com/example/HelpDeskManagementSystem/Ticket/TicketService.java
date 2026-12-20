package com.example.HelpDeskManagementSystem.ticket;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;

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
        if (!category.isActive() || category.getSupportTeam() == null || !category.getSupportTeam().isActive()) {
            throw new IllegalStateException("Category or its support team is unavailable");
        }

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
        if (request == null) {
            throw new IllegalArgumentException("Ticket update request cannot be null");
        }

        TicketEntity ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with ID: " + id));
        CategoryEntity category = findCategory(request.categoryId());
        if (!category.isActive() || category.getSupportTeam() == null || !category.getSupportTeam().isActive()) {
            throw new IllegalStateException("Category or its support team is unavailable");
        }

        mapper.updateEntity(ticket, request, category);
        return mapper.toResponse(ticketRepository.save(ticket));
    }

    @Transactional
    public void deleteTicket(Long id) {
        if (!ticketRepository.existsById(id)) {
            throw new ResourceNotFoundException("Ticket not found with ID: " + id);
        }
        ticketRepository.deleteById(id);
    }

    public TicketPageResponse searchTickets(TicketSearchRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Ticket search request cannot be null");
        }
        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? 10 : request.size();
        if (page < 0) {
            throw new IllegalArgumentException("Page cannot be negative");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Size must be between 1 and 100");
        }

        List<TicketEntity> filteredTickets = getFilteredAndSortedTickets(request);
        long totalElements = filteredTickets.size();
        int totalPages = (int) Math.ceil((double) totalElements / size);
        long offset = (long) page * size;
        List<TicketResponse> items = filteredTickets.stream()
                .skip(offset)
                .limit(size)
                .map(mapper::toResponse)
                .toList();

        return new TicketPageResponse(
                items,
                page,
                size,
                totalElements,
                totalPages,
                page < totalPages - 1,
                page > 0 && page < totalPages);
    }

    public String exportTickets(TicketSearchRequest request) {
        List<TicketEntity> tickets = getFilteredAndSortedTickets(request);
        log.info("Exporting {} tickets to CSV", tickets.size());
        return csvExporter.export(tickets);
    }

    private List<TicketEntity> getFilteredAndSortedTickets(TicketSearchRequest request) {
        Stream<TicketEntity> stream = ticketRepository.findAll().stream();
        if (request.search() != null && !request.search().isBlank()) {
            String keyword = request.search().toLowerCase(Locale.ROOT);
            stream = stream.filter(ticket -> contains(ticket.getTicketNumber(), keyword)
                    || contains(ticket.getTitle(), keyword)
                    || contains(ticket.getRequester() == null ? null : ticket.getRequester().getFullName(), keyword)
                    || contains(ticket.getRequester() == null ? null : ticket.getRequester().getEmail(), keyword));
        }
        if (request.categoryId() != null) {
            stream = stream.filter(ticket -> ticket.getCategory() != null
                    && request.categoryId().equals(ticket.getCategory().getId()));
        }
        if (request.priority() != null) {
            stream = stream.filter(ticket -> ticket.getPriority() == request.priority());
        }
        if (request.status() != null) {
            stream = stream.filter(ticket -> ticket.getStatus() == request.status());
        }

        Comparator<TicketEntity> comparator = getComparator(request.sortBy());
        String direction = request.direction() == null ? "DESC" : request.direction().toUpperCase(Locale.ROOT);
        if (!direction.equals("ASC") && !direction.equals("DESC")) {
            throw new IllegalArgumentException("Direction must be ASC or DESC");
        }
        if (direction.equals("DESC")) {
            comparator = comparator.reversed();
        }
        return stream.sorted(comparator).toList();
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

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private Comparator<TicketEntity> getComparator(String sortBy) {
        String field = sortBy == null ? "createdAt" : sortBy;
        return switch (field) {
            case "title" -> Comparator.comparing(
                    TicketEntity::getTitle,
                    Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "priority" -> Comparator.comparing(
                    TicketEntity::getPriority,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case "status" -> Comparator.comparing(
                    TicketEntity::getStatus,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case "ticketNumber", "reportNumber" -> Comparator.comparing(
                    TicketEntity::getTicketNumber,
                    Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "createdAt" -> Comparator.comparing(
                    TicketEntity::getCreatedAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            default -> throw new IllegalArgumentException("Unsupported sort field " + field);
        };
    }
}
