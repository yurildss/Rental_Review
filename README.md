# 🏡 Habitold

**Habitold** (antes RentalReview) é um aplicativo Android nativo desenvolvido em **Kotlin** com **Jetpack Compose**, que permite aos usuários registrarem e consultarem **avaliações de casas e apartamentos para aluguel**, baseando-se em **localização geográfica** (país, região, cidade) usando dados incluídos no próprio app.

---

## ✨ Funcionalidades

- 📍 Seleção de **país, região e cidade** funcionando offline
- 📝 Cadastro de **avaliações de imóveis alugados**, incluindo nota e comentário
- 💬 Visualização de avaliações no estilo **feed**
- 💭 Possibilidade de **comentar avaliações** de outros usuários
- 💡 Interface moderna e responsiva com **Jetpack Compose**
- 🔄 Arquitetura moderna com **ViewModel**, **StateFlow** e **Hilt**

---

## 🛠️ Tecnologias Utilizadas

- Kotlin
- Jetpack Compose
- Hilt (injeção de dependência)
- Coroutines + StateFlow
- Material Design 3
- Firestore

## Imagens
<img width="162" height="360" alt="Screenshot_20250903_091324" src="https://github.com/user-attachments/assets/4bd90b07-7b37-463a-b229-f1663f789efe" />
<img width="162" height="360" alt="Screenshot_20250903_091406" src="https://github.com/user-attachments/assets/2da3b26e-fecf-4773-b35a-41a30d3b3f18" />
<img width="162" height="360" alt="Screenshot_20250903_091445" src="https://github.com/user-attachments/assets/1d1103a8-afb1-4e4c-96ac-67d3fa1f5f1b" />
<img width="162" height="360" alt="Screenshot_20250903_091455" src="https://github.com/user-attachments/assets/4752dd68-8718-4668-832f-3dedd3961803" />
<img width="162" height="360" alt="Screenshot_20250903_091503" src="https://github.com/user-attachments/assets/638db863-a026-4fbe-a8b6-fb296d610207" />
<img width="162" height="360" alt="Screenshot_20250903_091512" src="https://github.com/user-attachments/assets/fb92802e-41ab-4baf-9863-1cb8042cb3f0" />
<img width="162" height="360" alt="Screenshot_20250903_091519" src="https://github.com/user-attachments/assets/502079d8-22f9-4b80-bd5f-01428c734d3f" />

## Dados de localização

Contém informações do [Countries States Cities Database](https://github.com/dr5hn/countries-states-cities-database), disponibilizadas aqui sob a [Open Database License (ODbL) v1.0](https://opendatacommons.org/licenses/odbl/1-0/). Os arquivos em `app/src/main/assets/locations` são um banco de dados derivado, sob a mesma licença; veja [NOTICE.txt](app/src/main/assets/locations/NOTICE.txt).

## Pré-requisitos

*   Android Studio (versão mais recente recomendada)
*   Kotlin configurado no Android Studio

## Como Compilar e Executar

1.  Clone o repositório:
2.  Abra o projeto no Android Studio.
3.  Aguarde o Gradle sincronizar as dependências.
4.  Execute o aplicativo em um emulador ou dispositivo Android.
