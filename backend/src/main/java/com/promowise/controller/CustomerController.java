package com.promowise.controller;

import com.promowise.customer.CustomerService;
import com.promowise.dto.CustomerDtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
@Tag(name = "Customer Intelligence", description = "RFM analysis, clustering segments, and customer insights")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @Operation(summary = "List customers with RFM metrics and segment classification")
    public List<CustomerDto> getCustomers(
        @RequestParam(required = false) String segment,
        @RequestParam(required = false) String search
    ) {
        return customerService.getAllCustomers(segment, search);
    }

    @GetMapping("/segments")
    @Operation(summary = "Get aggregated customer segment analytics")
    public List<CustomerSegmentSummaryDto> getSegments() {
        return customerService.getSegmentSummaries();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get customer profile and transaction history")
    public CustomerDetailDto getCustomerById(@PathVariable Long id) {
        return customerService.getCustomerDetail(id);
    }
}
