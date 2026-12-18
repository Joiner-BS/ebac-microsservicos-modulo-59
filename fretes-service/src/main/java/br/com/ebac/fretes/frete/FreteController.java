package br.com.ebac.fretes.frete;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/fretes")
public class FreteController {

    private final FreteService service;

    public FreteController(FreteService service) {
        this.service = service;
    }

    @PutMapping("/{regiao}")
    public FreteResponse definirTarifa(
            @PathVariable Regiao regiao,
            @Valid @RequestBody TarifaFreteRequest request) {

        return service.definirTarifa(regiao, request);
    }

    @GetMapping("/{regiao}")
    public FreteResponse calcular(@PathVariable Regiao regiao) {
        return service.calcular(regiao);
    }
}
