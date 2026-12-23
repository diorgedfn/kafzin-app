# Kafzin Café – Privacidade e LGPD (documento de apoio)

> Documento de apoio técnico, **não é parecer jurídico**. Antes de publicar o app, peça a revisão de um advogado ou de um profissional de proteção de dados. Itens entre colchetes **[ ]** precisam ser preenchidos por você.

Versão do aviso: 2026-12 · Última revisão: dezembro de 2026

---

## A. Aviso de Privacidade (versão pública)

Este texto é o mesmo exibido dentro do app (tela Privacidade e segurança). Se você alterá-lo no app (`Legal.kt`), altere aqui e aumente `VERSAO_AVISO`.

**1. Quem é o responsável.** O Kafzin Café é um aplicativo de apoio à gestão da lavoura de café. Responsável (controlador): **[NOME / CNPJ OU CPF]**. Canal para assuntos de privacidade e direitos do titular: **[E-MAIL]**.

**2. Dados que ficam só no seu celular.** Perfil (nome, telefone, e-mail, país), propriedades (nome, cidade, estado, contatos, descrição, posse da terra, documentação, certificações, cooperativa, % da renda vinda do café), talhões (área, altitude, plantas, sombra, consórcio), produção, custos, atividades, análises de solo, monitoramento de pragas, lotes de pós-colheita e vendas (inclusive o nome do comprador). Ficam guardados no aparelho, com criptografia. O aplicativo não tem conta de usuário e não envia esses dados para servidores do Kafzin.

**3. Dados enviados a serviços de terceiros** (somente se você ativar o recurso):
- *Clima e alertas*: nome da cidade da propriedade e coordenadas, para o Open-Meteo (previsão, chuva, temperatura, altitude).
- *Mercado*: dólar (AwesomeAPI), Selic e inflação (Banco Central) e widget de preços do CEPEA/ESALQ. Nenhum dado seu é enviado, mas esses serviços recebem seu endereço IP.
- *Diretório de parceiros*: o app baixa uma lista pública de profissionais, lojas e bancos (planilha do Google). O serviço recebe seu endereço IP.
- Ao tocar em WhatsApp, e-mail ou mapas, o app abre outro aplicativo, que recebe o que você escolheu enviar.

**4. Finalidades.** Gestão da lavoura e indicadores; alertas e informações de mercado; diretório de parceiros. Não usamos os dados para publicidade, perfilamento nem venda a terceiros. O app não tem anúncios nem ferramentas de rastreamento.

**5. Base legal.** Gestão da lavoura: tratamento feito por você, no seu aparelho. Recursos online: seu consentimento, revogável a qualquer momento. Parceiros do diretório: consentimento de cada parceiro, dado no formulário de cadastro.

**6. Segurança.** Criptografia AES-256 dos dados no aparelho (chave no Android Keystore); backup do Android desativado; conexões somente HTTPS; permissão apenas de internet; bloqueio opcional com PIN, padrão ou biometria e ocultação de conteúdo em capturas de tela.

**7. Retenção e eliminação.** Os dados ficam no aparelho até você apagá-los (botão em Privacidade e segurança) ou desinstalar o app. Cópias temporárias de exportação são apagadas após uma hora.

**8. Seus direitos (LGPD, art. 18).** Confirmação e acesso; correção; eliminação, bloqueio ou anonimização; portabilidade; informação sobre compartilhamento; informação sobre as consequências de não consentir; revogação do consentimento. Tudo pode ser feito no app ou pelo canal de contato.

**9. Crianças e adolescentes.** O app é destinado a maiores de 18 anos.

**10. Mudanças e autoridade.** Quando este aviso mudar, o app pedirá nova leitura. Você pode reclamar à Autoridade Nacional de Proteção de Dados (ANPD): gov.br/anpd.

---

## B. Termo de consentimento – cadastro de parceiros (cole no Google Forms)

Para profissionais, lojas e gerentes de banco que aparecem no diretório. Coloque como **primeira pergunta obrigatória** (caixa de seleção "Li e concordo"), sem marcar por padrão.

> **Autorizo o Kafzin ([CONTROLADOR]) a divulgar no aplicativo Kafzin Café os dados que informo neste formulário** (nome, empresa, descrição do serviço, cidade, WhatsApp e e-mail), para que produtores de café possam entrar em contato comigo.
>
> **Finalidade:** divulgar meu serviço ou produto no diretório do aplicativo.
> **Quem verá:** usuários do aplicativo. Os dados ficam guardados em planilha Google e só aparecem no app depois da aprovação do Kafzin.
> **Posso revogar este consentimento a qualquer momento**, pedindo a remoção por **[E-MAIL]**. Meus dados serão retirados do diretório em até **[X] dias**.
> Informo apenas dados profissionais. Li o Aviso de Privacidade em **[LINK]**.

Boas práticas: não peça CPF, endereço residencial nem data de nascimento; para gerentes de banco, use e-mail e telefone **profissionais**; confirme o consentimento antes de marcar "SIM" na coluna de aprovação.

---

## C. Registro simplificado das operações de tratamento (art. 37)

| Operação | Dados | Titulares | Finalidade | Base legal | Compartilhamento | Retenção | Segurança |
|---|---|---|---|---|---|---|---|
| Gestão da lavoura no app | Perfil, propriedades, talhões, produção, custos, lotes, vendas | Produtor (usuário) | Gestão e indicadores | Tratamento pelo próprio titular, no aparelho | Nenhum (só no aparelho) | Até apagar | Criptografia AES-256, sem backup, bloqueio opcional |
| Clima e alertas | Cidade, coordenadas, IP | Produtor | Previsão e alertas | Consentimento (art. 7, I) | Open-Meteo | Não guardamos | HTTPS |
| Mercado | IP | Produtor | Cotações, dólar, juros | Consentimento | AwesomeAPI, Banco Central, CEPEA/ESALQ | Não guardamos | HTTPS, WebView restrito |
| Diretório (leitura) | IP | Produtor | Mostrar parceiros | Consentimento | Google (planilha) | Cópia local até desativar | HTTPS, limite de tamanho |
| Diretório (parceiros) | Nome, empresa, descrição, cidade, WhatsApp, e-mail | Profissionais, lojas, bancos | Divulgação | Consentimento do parceiro | Google Forms/Sheets; usuários do app | Até revogação | Aprovação manual, só campos necessários |

Se o app passar a ter conta, nuvem ou sincronização, este registro, o aviso e a análise de risco precisam ser refeitos.

---

## D. Pedidos dos titulares (art. 18 e 19)

1. Receba pelo canal **[E-MAIL]** e confirme a identidade de forma proporcional.
2. Confirmação da existência de tratamento e acesso: resposta imediata em formato simplificado ou, por declaração completa, em até 15 dias (art. 19).
3. Correção, eliminação ou revogação do consentimento: faça no mesmo prazo e comunique quem recebeu os dados, quando for o caso.
4. Pedidos sobre dados do app no celular: oriente o uso de Privacidade e segurança (resumo, exportar JSON, apagar tudo, revogar).
5. Pedidos sobre dados de parceiros: localize na planilha, remova a linha e confirme por escrito.

---

## E. Plano de resposta a incidentes (art. 48; Resolução CD/ANPD nº 15/2024)

1. **Detectar e conter:** vazamento da planilha de parceiros, acesso indevido à conta Google, repositório ou chave comprometidos.
2. **Avaliar:** quais dados, quantos titulares, risco ou dano relevante (dados pessoais e profissionais de contato).
3. **Registrar** o incidente e as decisões (o regulamento exige registro).
4. **Comunicar** à ANPD e aos titulares afetados em até **3 dias úteis** do conhecimento, quando houver risco ou dano relevante; informações complementares em até 20 dias úteis.
5. **Corrigir e aprender:** trocar senhas e chaves, retirar a planilha pública, ajustar este documento.

---

## F. Checklist

**Implementado no app**
- [x] Dados do app criptografados no aparelho (AES-256-GCM, Android Keystore)
- [x] Backup e transferência de dados do Android desativados
- [x] Somente HTTPS (sem tráfego em texto aberto)
- [x] Permissão apenas de internet (sem localização, contatos ou câmera)
- [x] Escolha explícita de recursos online no primeiro uso, revogável depois
- [x] Ver resumo, exportar (JSON) e apagar todos os dados no app
- [x] Bloqueio opcional com PIN, padrão ou biometria; ocultação em capturas de tela
- [x] WebView do CEPEA restrito (sem arquivos, sem geolocalização, só HTTPS e domínios do CEPEA)
- [x] Links limitados a https, e-mail, mapa e telefone; validação de e-mail e WhatsApp do diretório
- [x] Diretório: só HTTPS, limite de tamanho, cópia apagada ao desativar
- [x] Exportações temporárias apagadas após 1 hora

**Pendências suas antes de publicar**
- [ ] Preencher **controlador** e **e-mail do canal do titular** em `Legal.kt`
- [ ] Publicar o Aviso (seção A) em uma página pública (por exemplo, GitHub Pages) e usar o link no formulário e na loja
- [ ] Configurar o Google Forms com o termo da seção B e a coluna "aprovado"
- [ ] Manter o repositório **privado**. O arquivo `debug.keystore` está no repositório e é público para quem tem acesso: para distribuir a usuários reais, gere uma chave de assinatura **privada**, guarde-a fora do repositório (GitHub Secrets) e publique por canal oficial (Google Play com assinatura do Play)
- [ ] Decidir sobre o encarregado (DPO): agentes de pequeno porte podem ter regime simplificado (Resolução CD/ANPD nº 2/2022), mas precisam de canal de comunicação
- [ ] Revisar termos de uso dos serviços de terceiros (Google, Open-Meteo, AwesomeAPI) e o uso comercial dos dados do CEPEA (licença CC BY-NC: peça autorização se o app for pago)
- [ ] Avaliar transferência internacional de dados (art. 33), pois a planilha Google e o Open-Meteo podem usar servidores fora do Brasil
- [ ] Formulário de segurança de dados e política de privacidade exigidos pela loja (Google Play)
- [ ] Revisão jurídica final

---

## G. Fontes consultadas

- Lei nº 13.709/2018 (LGPD): arts. 5, 6, 7, 8, 9, 14, 18, 19, 33, 37, 41, 46 e 48
- ANPD, Resolução CD/ANPD nº 15/2024 (comunicação de incidentes): https://www.normasbrasil.com.br/norma/resolucao-15-2024_458235.html
- ANPD, Resolução CD/ANPD nº 2/2022 (agentes de pequeno porte): https://www.normasbrasil.com.br/norma/resolucao-2-2022_426801.html
- Guia para elaboração de avisos de privacidade (Governo Digital): https://www.gov.br/governodigital/pt-br/privacidade-e-seguranca/ppsi-2.0/arquivos/guia-para-elaboracao-de-avisos-de-privacidade-v1-0-17062026.pdf
- Cartilha LGPD e Privacy by Design (ANAC): https://www.gov.br/anac/pt-br/acesso-a-informacao/seguranca-da-informacao/tratamento-de-dados-pessoais/CartilhaLGPDPrivacybyDesign.pdf
- CEPEA/ESALQ, metodologia do café arábica: https://cepea.org.br/br/metodologia/metodologia-cafe-arabica-cepea-esalq.aspx
- CEPEA/ESALQ, metodologia do café robusta: https://cepea.org.br/br/metodologia/metodologia-cafe-robusta-cepea-esalq.aspx
