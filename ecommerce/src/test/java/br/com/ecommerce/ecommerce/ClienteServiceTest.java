package br.com.ecommerce.ecommerce;

import br.com.ecommerce.ecommerce.model.Cliente;
import br.com.ecommerce.ecommerce.repository.ClienteRepository;
import br.com.ecommerce.ecommerce.service.ClienteService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Testes unitários para a classe de serviço ClienteService utilizando Mockito.
 * 
 * Explicações didáticas para os alunos:
 * 1. @ExtendWith(MockitoExtension.class): Habilita o ciclo de vida do Mockito no JUnit 5.
 * 2. @Mock: Cria um "dublê de teste" (mock) para a interface ClienteRepository.
 *    Nenhum acesso real ao banco de dados H2 ou MySQL é feito aqui.
 * 3. @InjectMocks: Cria uma instância de ClienteService e injeta automaticamente
 *    os mocks declarados (ClienteRepository) em seu construtor/campos.
 * 4. Padrão AAA (Arrange, Act, Assert) é mantido para clareza e estrutura.
 */
@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    private ClienteRepository repository;

    @InjectMocks
    private ClienteService service;

    @Test
    void deveSalvarClienteComSucesso_QuandoEmailECpfNaoEstaoEmUso() {
        // Arrange (Preparar)
        Cliente cliente = new Cliente();
        cliente.setId(1L);
        cliente.setNome("Maria Silva");
        cliente.setEmail("maria.silva@email.com");
        cliente.setCpf("123.456.789-00");

        // Simula que o repositório não encontrará e-mail ou CPF duplicados
        when(repository.findByEmail(cliente.getEmail())).thenReturn(Optional.empty());
        when(repository.findByCpf(cliente.getCpf())).thenReturn(Optional.empty());
        // Simula o salvamento retornando o próprio cliente
        when(repository.save(cliente)).thenReturn(cliente);

        // Act (Executar)
        Cliente clienteSalvo = service.salvar(cliente);

        // Assert (Verificar)
        assertNotNull(clienteSalvo, "O cliente salvo não deveria ser nulo.");
        assertEquals(cliente.getNome(), clienteSalvo.getNome(), "O nome do cliente salvo deve corresponder.");
        assertEquals(cliente.getEmail(), clienteSalvo.getEmail(), "O e-mail do cliente salvo deve corresponder.");
        
        // Verifica se o método save do repositório foi invocado exatamente 1 vez
        verify(repository, times(1)).save(cliente);
    }

    @Test
    void deveLancarExcecao_QuandoEmailJaEstaEmUsoPorOutroCliente() {
        // Arrange (Preparar)
        Cliente clienteExistente = new Cliente();
        clienteExistente.setId(2L); // ID diferente
        clienteExistente.setNome("Maria Oliveira");
        clienteExistente.setEmail("maria.silva@email.com");

        Cliente novoCliente = new Cliente();
        novoCliente.setId(1L); // Tentando salvar com ID 1L
        novoCliente.setNome("Maria Silva");
        novoCliente.setEmail("maria.silva@email.com");

        // Simula que o repositório encontrará o e-mail em uso por outro cliente
        when(repository.findByEmail(novoCliente.getEmail())).thenReturn(Optional.of(clienteExistente));

        // Act & Assert (Executar & Verificar)
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            service.salvar(novoCliente);
        }, "Deveria lançar IllegalArgumentException devido ao e-mail duplicado.");

        assertEquals("O e-mail informado já está cadastrado para outro cliente.", exception.getMessage());
        
        // Garante que o método save do repositório NUNCA foi chamado
        verify(repository, never()).save(any());
    }

    @Test
    void deveLancarExcecao_QuandoCpfJaEstaEmUsoPorOutroCliente() {
        // Arrange (Preparar)
        Cliente clienteExistente = new Cliente();
        clienteExistente.setId(2L); // ID diferente
        clienteExistente.setNome("João Oliveira");
        clienteExistente.setEmail("joao@email.com");
        clienteExistente.setCpf("123.456.789-00");

        Cliente novoCliente = new Cliente();
        novoCliente.setId(1L);
        novoCliente.setNome("Maria Silva");
        novoCliente.setEmail("maria.silva@email.com");
        novoCliente.setCpf("123.456.789-00"); // Mesmo CPF

        // Simula e-mail disponível, mas CPF já em uso
        when(repository.findByEmail(novoCliente.getEmail())).thenReturn(Optional.empty());
        when(repository.findByCpf(novoCliente.getCpf())).thenReturn(Optional.of(clienteExistente));

        // Act & Assert (Executar & Verificar)
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            service.salvar(novoCliente);
        }, "Deveria lançar IllegalArgumentException devido ao CPF duplicado.");

        assertEquals("O CPF informado já está cadastrado para outro cliente.", exception.getMessage());
        
        // Garante que o método save do repositório NUNCA foi chamado
        verify(repository, never()).save(any());
    }

    @Test
    void deveExcluirClienteComSucesso_QuandoClienteExiste() {
        // Arrange (Preparar)
        Long clienteId = 1L;
        when(repository.existsById(clienteId)).thenReturn(true);
        doNothing().when(repository).deleteById(clienteId);

        // Act (Executar)
        assertDoesNotThrow(() -> service.excluir(clienteId), "A exclusão não deveria lançar nenhuma exceção.");

        // Assert (Verificar)
        verify(repository, times(1)).deleteById(clienteId);
    }

    @Test
    void deveLancarExcecao_AoExcluirClienteInexistente() {
        // Arrange (Preparar)
        Long clienteId = 999L;
        when(repository.existsById(clienteId)).thenReturn(false);

        // Act & Assert (Executar & Verificar)
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            service.excluir(clienteId);
        }, "Deveria lançar IllegalArgumentException para ID inexistente.");

        assertEquals("Cliente não encontrado com o ID: 999", exception.getMessage());
        
        // Garante que deleteById nunca foi chamado
        verify(repository, never()).deleteById(anyLong());
    }
}
