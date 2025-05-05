# 📊 Análise de Desempenho da Solução `RepositoryReflect`

## 🎯 Objetivo do Trabalho

O objetivo deste trabalho foi o desenvolvimento de um Repositório genérico para uma aplicação de troca de mensagens, com base em Kotlin e PostgreSQL. A abordagem proposta deveria minimizar a duplicação de código entre entidades e facilitar a sua manutenção, através do uso de  reflexão.

Para isso, foi implementada a classe `RepositoryReflect`, que recorre à biblioteca de reflexão de Kotlin para mapear automaticamente de queries SQL (`ResultSet`) para instâncias das classes de domínio e de instâncias de classes de domínio para SQL.

A solução cobre atualmente as operações fundamentais do modelo **CRUD**:
- **Read** (`getById`, `getAll`)
- **Update** (`update`)
- **Delete** (`deleteById`)

A operação de **Create** (`insert`) **não foi implementada**.

---

## ⚖️ Solução de Referência (Baseline)

Como termo de comparação, foi usada uma implementação manual baseada em JDBC puro. Esta abordagem representa a baseline de desempenho ideal, pois não envolve reflexão nem abstrações genéricas, sendo 100% especializada por entidade.

---

## 🛑 Regressões Identificadas Durante o Desenvolvimento

Durante a fase inicial de benchmarking, recorremos a uma análise orientada com apoio de ferramentas de **Inteligência Artificial** para identificar os principais fatores de overhead. Esta análise sugeriu três potenciais fontes de custo:

1. O uso de `callBy` para instanciar objetos por reflexão.
2. A criação recorrente de `RepositoryReflect` para objetos nested.
3. A repetição de chamadas a `memberProperties` via reflexão.

No entanto, a primeira abordagem aplicada foi a introdução de **caches para repositórios nested** e **propriedades refletidas** (`memberProperties`). Surpreendentemente, essas alterações **pioraram o desempenho**, fazendo com que o tempo médio de execução do `getAll()` subisse para:


```
RepositoryReflect.getAllChannels ≈ 19,674 ns/op
```

ℹ️ **Nota:** O tempo inicial da implementação base de `RepositoryReflect`, antes de qualquer otimização ou regressão, era:

```
RepositoryReflect.getAllChannels ≈ 11,494 ns/op
```
🧠 **Conclusão desta fase:** O fator com maior impacto negativo era, de facto, o uso de `callBy`, seguido da criação redundante de instâncias `RepositoryReflect`. Só em terceiro lugar estavam os acessos refletidos a propriedades.

---

## 🔧 Estratégias de Otimização

Com base na análise anterior, optámos por otimizar **de acordo com o impacto estimado**:

### ✅ Substituição de `callBy` por `call`

- **Problema:** `callBy` é mais lenta devido ao suporte a argumentos opcionais e nomeados.
- **Solução:** Utilizar `call` com os argumentos ordenados corretamente.
- **Impacto:** **Melhoria mais significativa (~38%)**.

### ✅ Cache de repositórios nested

- **Motivação:** Evitar a criação repetida de `RepositoryReflect` para os mesmos tipos.
- **Solução:** Utilização de `Map<KClass<*>, Repository<*, *>>`.
- **Impacto:** ~15% de melhoria.

### ✅ Cache de `memberProperties`

- **Motivação:** A chamada a `memberProperties` é pesada.
- **Solução:** Cache global por tipo.
- **Impacto:** ~17% de melhoria.

---

## 📈 Resultados de Desempenho

| Implementação                    | Tempo médio (`ns/op`) | Erro padrão (`ns`) | Diferença relativa |
|----------------------------------|------------------------|---------------------|---------------------|
| JDBC (baseline)                  | 763.846                | ± 14.111            | 1.0× (referência)   |
| RepositoryReflect (inicial)     | 11,494.308             | ± 278.367           | 15.0× mais lento    |
| Após regressões                 | 19,674.439             | ± 515.747           | ~25.8× mais lento   |
| Após otimizações finais         | **4,966.170**          | ± 466.846           | **~6.5× mais lento** |

---

## ❌ Problemas Identificados (Não Resolvidos)

### 1. Acesso a propriedades via reflexão

- O uso de `property.getter.call(...)` ainda é pesado.
- Alternativas como `javaField.get(...)` poderiam melhorar o desempenho à custa de segurança de tipos.

### 2. Cálculo de `getColumnName`

- A anotação `@Column` é lida via reflexão a cada acesso.
- Uma cache adicional poderia melhorar ainda mais.

### 3. Reconstrução de `mapFromResultSet` por linha

- Cada chamada a `getAll()` reconstrói o mapeamento de argumentos de construtor.
- O ideal seria gerar e colocar em cache funções de mapeamento por tipo.

---

## 🧪 Modelo de Domínio para Testes

Criamos um modelo de domínio focado num sistema de gestão de eventos musicais para criarmos testes unitários especificos.
Este modelo inclui três entidades principais com associações entre elas e utiliza dois tipos enum para representar características
específicas do domínio.

### 📦 1. Entidades

`Event`

**Representa um evento musical que:**

- Tem um id, name e location

- Está associado a uma playlist (playlist_id) 

- Destaca uma música específica (music_id)

`Music`

**Define uma música individual com:**

- id, title, artist 

- Um género musical representado pelo enum MusicGenre 

`Playlist`

**Representa uma coleção de músicas, com:**

- id, name 

- Um nível de visibilidade, definido pelo enum PlaylistVisibility 


### 🧩 2. Enum types

`MusicGenre`

**Enum para definirmos géneros musicais :**

- POP

- ROCK

`PlaylistVisibility`

**Enum que indica a visibilidade da playlist:**

- PUBLIC  

- PRIVATE  

### 🔗 3. Associações

`Event → Playlist:` Relação muitos-para-um, onde cada evento referencia uma playlist específica.

`Event → Music:` Relação muitos-para-um, onde cada evento destaca uma música específica.

**Estas associações são mapeadas com as anotações `@Column`, permitindo testar:**

- Resolução de dependências entre as entidades;

- Integridade referencial;

- Carregamento correto de enums e objetos relacionados.

___

## ⚙️ Expansão para Dynamic utilizando bytecode

A segunda parte do trabalho consistiu em substituir o mecanismo de reflexão usado no RepositoryReflect por uma abordagem baseada na geração dinâmica de bytecode utilizando a Class-File API do Java.

---

## 🏗️ Arquitetura da Solução Dinâmica
**Transição de Reflexão para Bytecode:**

- Eliminámos a criação reflexiva de objetos (ctor.callBy()) em favor da geração direta de bytecode

**Geração de Classes Especializadas:**

- Para cada entidade de domínio (ex: User, Channel), geramos dinamicamente uma classe específica (ex: RepositoryDynUser)

- Estas classes estendem do RepositoryReflect e implementam o mapeamento ResultSet → Entidade de forma estática


- Esta classe:
    - Estende `RepositoryReflect`
    - Tem um construtor compatível
    - **Override** a função `mapRowFromResultSet` com código bytecode diretamente construído, sem utilizarmos reflexão para criar instâncias.
- Utilizamos a reflexão apenas para metainformação (como tipos, anotação `@Column`, etc.), mas **não para instanciar objetos**.

---

## ✅ Passos Implementados

1. **Criação dos Baselines de apoio à implementação do bytecode da função **buildRepositoryByteArray****.
2. **Criação do esqueleto da classe** `RepositoryDyn<T>` com construtor compatível.
3. **Implementação progressiva do override ao método `mapRowFromResultSet`:**
    - Suporte a tipos primitivos, `String` e `Date`.
    - Suporte a tipos `enum`.
    - Suporte a associações (`1:1`) via chamadas recursivas ao `loadDynamicRepo`.
4. **Generalização para múltiplos testes**:
    - Atualização dos testes (`User`, `Channel`, `Message`) para parametrização com `RepositoryReflect` e `RepositoryDyn`.
    - Suporte a modelos de domínio adicionais definidos na Parte 1.3.
5. **Benchmarking comparativo** com todas as abordagens: manual, reflexão e dinâmica.

---

## 📊 Resultados de Benchmark

| Implementação        | Tempo médio (`ns/op`) | Diferença relativa |
|----------------------|------------------------|---------------------|
| JDBC (manual)        | 1261.251 ± 30.905      | 1.0×                |
| RepositoryDyn        | **1176.893 ± 4.402**   | **0.93× mais rápida** |
| RepositoryReflect    | 9218.740 ± 206.643     | ~7.3× mais lenta    |


## 📊 Resultados de Benchmark com testes do nosso domínio
| Implementação                                     | Tempo médio (`ns/op`)  | Diferença relativa       |
|---------------------------------------------------|------------------------|--------------------------|
| RepositoryDyn (GetAllEvents)                     | 1824.042 ± 23.111      | ~9.3× mais lenta que JDBC |
| JDBC (manual) (GetAllEvents)                     | 196.700 ± 17.628       | 1.0×                     |
| RepositoryReflect (GetAllEvents)                | 2285.204 ± 289.540     | ~11.6× mais lenta que JDBC |
---

## 📌 Conclusão


O `RepositoryReflect` aproxima-se de forma surpreendente do desempenho da implementação manual com JDBC, considerando a complexidade introduzida pela reflexão.

- A versão otimizada é cerca de **6.5× mais lenta que o JDBC**, mas ganhou **mais de 2× de velocidade em relação à sua versão inicial.**
- Representa um bom compromisso entre **flexibilidade** e **desempenho aceitável**.

O `RepositoryDynamic` de bytecode demonstrou ser uma evolução significativa em relação à abordagem baseada em reflexão, alcançando os objetivos propostos com excelentes resultados.

- Tivemos Ganhos de Performance reduzindo o overhead em ~7x comparado à solução reflexiva, aproximando-se do desempenho da implementação manual JDBC (apenas 7% mais lenta). 

