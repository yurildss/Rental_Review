# Página do Habitold na Play Store

- `icon-512.png`: ícone.
- `pt-BR` e `en-US`: textos (`textos.md`), imagem de destaque (`banner-1024x500.png`) e capturas de tela, já na ordem.
- `formularios.md`: respostas para os formulários do Play Console.

## Refazer as imagens

Quando as telas mudarem (precisa do Python com Pillow):

```bash
e2e/run.sh 'EndToEndTest#storeScreenshots'
python3 store/make_images.py app/build/outputs/connected_android_test_additional_output/debugAndroidTest/connected/*/
```

As avaliações das imagens são inventadas e as fotos são desenhos feitos para isso.
