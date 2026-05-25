package br.com.ecommerce.ecommerce.controller;

import br.com.ecommerce.ecommerce.exception.EstoqueInsuficienteException;
import br.com.ecommerce.ecommerce.model.Cliente;
import br.com.ecommerce.ecommerce.model.ItemPedido;
import br.com.ecommerce.ecommerce.model.Pedido;
import br.com.ecommerce.ecommerce.model.Produto;
import br.com.ecommerce.ecommerce.service.ClienteService;
import br.com.ecommerce.ecommerce.service.PedidoService;
import br.com.ecommerce.ecommerce.service.ProdutoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.ArrayList;
import java.util.List;

@Controller
public class PedidoController {

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private ProdutoService produtoService;

    @GetMapping("/pedidos")
    public String listar(Model model) {
        model.addAttribute("pedidos", pedidoService.listarTodos());
        model.addAttribute("page", "pedidos");
        return "pedidos";
    }

    @GetMapping("/checkout")
    public String exibirCheckout(Model model) {
        model.addAttribute("clientes", clienteService.listarTodos());
        model.addAttribute("produtos", produtoService.listarTodos());
        model.addAttribute("page", "checkout");
        return "checkout";
    }

    @PostMapping("/checkout/comprar")
    public String processarCheckout(
            @RequestParam("clienteId") Long clienteId,
            @RequestParam(value = "produtoId", required = false) List<Long> produtoIds,
            @RequestParam(value = "quantidade", required = false) List<Integer> quantidades,
            RedirectAttributes redirectAttributes) {

        if (produtoIds == null || quantidades == null || produtoIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Selecione pelo menos um produto para realizar a compra.");
            return "redirect:/checkout";
        }

        try {
            // 1. Busca o cliente
            Cliente cliente = clienteService.buscarPorId(clienteId)
                    .orElseThrow(() -> new IllegalArgumentException("Cliente não encontrado com o ID: " + clienteId));

            // 2. Instancia o Pedido
            Pedido pedido = new Pedido();
            pedido.setCliente(cliente);

            // 3. Monta os itens do pedido
            for (int i = 0; i < produtoIds.size(); i++) {
                Long prodId = produtoIds.get(i);
                Integer qtd = quantidades.get(i);

                // Ignora produtos que foram submetidos com quantidade nula, vazia ou menor que 1
                if (qtd == null || qtd <= 0) {
                    continue;
                }

                Produto produto = produtoService.buscarPorId(prodId)
                        .orElseThrow(() -> new IllegalArgumentException("Produto não encontrado com o ID: " + prodId));

                ItemPedido item = new ItemPedido();
                item.setProduto(produto);
                item.setQuantidade(qtd);
                item.setPrecoUnitario(produto.getPreco()); // Preenche provisoriamente, o service recalcula formalmente

                pedido.adicionarItem(item);
            }

            if (pedido.getItens().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Por favor, selecione pelo menos um produto com quantidade maior que zero.");
                return "redirect:/checkout";
            }

            // 4. Invoca o serviço transacional
            Pedido pedidoSalvo = pedidoService.criarPedido(pedido);

            // Transação bem sucedida -> COMMIT!
            redirectAttributes.addFlashAttribute("success", 
                    String.format("Transação Realizada com Sucesso (Commit)! O pedido #%d no valor total de R$ %,.2f foi gerado e os estoques dos produtos foram deduzidos.", 
                            pedidoSalvo.getId(), pedidoSalvo.getTotal()));

            return "redirect:/pedidos";

        } catch (EstoqueInsuficienteException e) {
            // Transação falhou devido à lógica de negócio -> ROLLBACK automático!
            redirectAttributes.addFlashAttribute("acidError", e.getMessage());
            redirectAttributes.addFlashAttribute("selectedClienteId", clienteId);
            return "redirect:/checkout";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erro ao processar a compra: " + e.getMessage());
            return "redirect:/checkout";
        }
    }
}
