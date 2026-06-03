package co.edu.uptc.ms_contracts.controllers;

import co.edu.uptc.shared.security.RoleScopeCatalog;
import co.edu.uptc.shared.security.annotations.RequiresScope;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import co.edu.uptc.ms_contracts.dto.ContractResponse;
import co.edu.uptc.ms_contracts.dto.CreateContractRequest;
import co.edu.uptc.ms_contracts.dto.UpdateContractRequest;
import co.edu.uptc.ms_contracts.service.ContractService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/contracts")
public class ContractController {
    @Autowired
    private ContractService service;

    @PostMapping
    @RequiresScope(RoleScopeCatalog.CREATE_CONTRACT)
    public ResponseEntity<ContractResponse> create(
            @Valid @RequestBody CreateContractRequest req,
            @RequestHeader("X-User") String changedBy,
            @RequestHeader("X-Scopes") String scopes) {
        ContractResponse response = service.createContract(req, changedBy, scopes);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @RequiresScope(RoleScopeCatalog.UPDATE_CONTRACT)
    public ResponseEntity<ContractResponse> updateContract(
            @PathVariable UUID id,
            @RequestBody UpdateContractRequest req,
            @RequestHeader("X-User") String changedBy,
            @RequestHeader("X-Scopes") String scopes) {

        ContractResponse response = service.updateContract(id, req, changedBy, scopes);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<List<ContractResponse>> getContracts() {
        return ResponseEntity.ok(service.getContracts());
    }
}