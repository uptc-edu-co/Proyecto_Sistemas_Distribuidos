package co.edu.uptc.ms_contracts.controllers;

import co.edu.uptc.ms_contracts.service.ContractService;
import co.edu.uptc.shared.security.RoleScopeCatalog;
import co.edu.uptc.shared.security.annotations.RequiresScope;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/contracts")
public class ContractPdfController {

    private final ContractService contractService;

    public ContractPdfController(ContractService contractService) {
        this.contractService = contractService;
    }

    @GetMapping("/{id}/pdf")
    @RequiresScope(RoleScopeCatalog.VIEW_CONTRACTS_BY_ID)
    public ResponseEntity<byte[]> getPdf(@PathVariable("id") UUID id) {
        try {
            byte[] pdfBytes = contractService.getContractPdf(id);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "contrato-" + id + ".pdf");

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }
}
