#!/bin/sh
# Downloads the pinned mods and shader packs used to test compatibility, with checksums from Modrinth.
# Everything stays inside this project under .gradle/compat/. Nothing global is changed.
# See docs/code-base-setup.md#test-with-other-mods.
set -eu

root="$(cd "$(dirname "$0")/.." && pwd)/.gradle/compat"
mkdir -p "$root/mods" "$root/shaderpacks"

# fetch <folder>/<name> <path below cdn.modrinth.com/data> <SHA-512>
fetch() {
    file="$root/$1"
    if [ ! -f "$file" ]; then
        curl -fsSL --remove-on-error -o "$file.part" "https://cdn.modrinth.com/data/$2"
        printf '%s  %s\n' "$3" "$file.part" | shasum -a 512 -c - > /dev/null || {
            rm -f "$file.part"
            echo "Checksum mismatch: $1" >&2
            exit 1
        }
        mv "$file.part" "$file"
    fi
    echo "$1"
}

fetch mods/sodium.jar \
    'AANobbMI/versions/Q5eO2uNw/sodium-fabric-0.9.4%2Bmc26.4.jar' \
    e4dea8840af5397584f0b665b6acc551ce0170e41f47428b11f18755269203c7ab3133d89e171ea28af14dfdad279e328252246e7d1d137315e258df6cb3f391
fetch mods/iris.jar \
    'YL57xq9U/versions/ZPKMScvh/iris-fabric-1.12.4%2Bmc26.4.jar' \
    fa6d570ea23344e18ae9411fa6d15a6bd5271dead1a246ea6a65160555b399d05da444d4ee44a3f2eb1a08af4f327e38c621c57247b296deda3ed36ff7619cae
fetch mods/lithium.jar \
    'gvQqBUqZ/versions/TeGISspc/lithium-fabric-0.27.0%2Bmc26.4.jar' \
    1d0913abd81d71841010208f813e9c641a3072ee85a28f2fedc10138ac83d4a395270b624f7157431d31f73bfe2207c367ac82aa436963a62c0e69ed40ede0d6
fetch mods/ferrite-core.jar \
    'uXXizFIs/versions/d5ddUdiB/ferritecore-9.0.0-fabric.jar' \
    d81fa97e11784c19d42f89c2f433831d007603dd7193cee45fa177e4a6a9c52b384b198586e04a0f7f63cd996fed713322578bde9a8db57e1188854ae5cbe584
fetch mods/immediatelyfast.jar \
    '5ZwdcRci/versions/VMPIPJjH/ImmediatelyFast-Fabric-1.18.0%2B26.4.jar' \
    b17df2327e6053c9568cbee7bcd0f283b93f9520ebc70b5cfcd1499261ef8253d6216d932b1a288b561b2809c35804688df7f6948dae16f55a733d0b8be9895f
fetch mods/entityculling.jar \
    'NNAgCjsB/versions/kPeEL9g4/entityculling-fabric-1.12.3-mc26.4.jar' \
    5daf2bded02d9c6648bea87febe9d2d5a870b66c36057543126bfb16efe10201ade14fd86a0627c4216f080c2f1cee405217205595d0cba51ef593e5de39d44f
fetch mods/krypton.jar \
    'fQEb0iXm/versions/2nI9XGAq/krypton-0.3.3.jar' \
    bc716c934419c7aef55d5d421332cfa7714f371d56ccbf99924f7448e2c2948d43c959e2eb4fb76d4f1adea3e6838e46090f2ef0d5e32af7fddce16b8359c45f
fetch mods/moreculling.jar \
    '51shyZVL/versions/cBIRPdu5/moreculling-fabric-26.4-1.10.0-beta.1.jar' \
    24fb0eb25b3fba3c1115e90e03c2cb324793503854331ae5c4cdc86745191d3d7122d7585c9cbe2fc736d114b1abfc909017754b85208dd7e4416ffad3e6557c
fetch mods/cloth-config.jar \
    '9s6osm5g/versions/FFM7lJli/cloth-config-fabric-26.4.173.jar' \
    8531e02454f7385ed74e94045ec4e67752d229d28e6486c0b4a51b37a2acb61394427fef2613772212f0fbdb8b10d5822fc96d8c7d7ca72cffee3f9f46a6c4a1
fetch mods/sodium-extra.jar \
    'PtjYWJkn/versions/ay38rG5p/sodium-extra-fabric-0.9.9%2Bmc26.4.jar' \
    6afeba4628febd30677dedad78aba5b8cf2752da4b5363107828ab48bc3ad9f2027a1bdd475b9a72cf31c1de29a6129fc317aad8fb0472064832ae0f5bd568df
fetch mods/lambdynamiclights.jar \
    'yBW8D80W/versions/i3VUuG4o/lambdynamiclights-4.14.1%2B26.4.jar' \
    9f52e496d89869ef23d307f9a7074bab547868bede750edf926572ece71fd6877c7cc700856c9336079098a0f75c0ecdca0c01d20175ff546d473bc5f830d89c
fetch mods/not-enough-animations.jar \
    'MPCX6s5C/versions/I7yBq24r/notenoughanimations-fabric-1.12.8-mc26.4.jar' \
    d264a7bbf0083f2f2d4dbc9c44fd36682797574eb63bae874d326ca9d515ddc8d53ce7a050b3a26f71552908d14316a14e80b2e293d25234f147c236e308d19c
fetch mods/3dskinlayers.jar \
    'zV5r3pPn/versions/FkP6Rsat/skinlayers3d-fabric-1.12.0-mc26.4.jar' \
    808a7ae614e520031173907ba07765061f780d340feee845aa32f27bcec6b91f176a2ccfba26a5286f19bb602d7b58c720bd827e4bf53a57262efe7b948ce538
fetch mods/jade.jar \
    'nvQzSEkH/versions/b5M4b86v/Jade-mc26.4-Fabric-26.4.1.jar' \
    e382354d7677493781267f7bfcc79337166c5df4d90ad375a10c27f84aab7af9ce203a12a012c7f18867f1b5b5239bdf7e16a72f3f5cab040b659d1f431904c3
fetch mods/c2me-fabric.jar \
    'VSNURh3q/versions/2OBXCS1e/c2me-fabric-mc26.4-0.4.2-alpha.0.159.jar' \
    cd15c4396b1b947ce2979df2f17afee6fa7e40135ceb8268451b20bfd46432a4736860865da166a7acca41f234b1fe77016a2ff9d177124e54586791487dc4ae
fetch shaderpacks/complementary.zip \
    'HVnmMxH1/versions/fokAwHpM/ComplementaryReimagined_r5.10.1.zip' \
    0dd864b05e7682b7321111ffce667b7599bf61f8e99a53790a5fd6911cd16809e4b8f381b5d6b316e930e14eafafe1eb8b6e69a99c51459f931078edb224321e
fetch shaderpacks/bsl.zip \
    'Q1vvjJYV/versions/UOovZBcu/BSL_v10.1.9.zip' \
    859cce5cb6f4601bdf3e26b94411d3434e080c3af71086910eea558f00b1e5f8fd318efe8294caf408a54e1e6e0e7a04e738948bdeefb493de48e23ce88dd250
fetch shaderpacks/makeup.zip \
    'izsIPI7a/versions/lmC9ppNR/MakeUp-UltraFast-9.6b.zip' \
    a44b5d1fc74d62aae61b91c76ee84d2213547586b79119ab84926b78e30cafd01ed7ded3451f478fd1634f2e7026e839b828a4eb197ccf4408f599d23dc2dce4
