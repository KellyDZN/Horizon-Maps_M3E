"""The newest entry of ForkNews.kt as the text of a GitHub release. Prints the version's name with --name."""
import re, sys
s = open('app/src/main/kotlin/com/headunit/launcher/ForkNews.kt', encoding='utf-8').read()
name = re.search(r'const val NAME = "([^"]+)"', s)[1]
if '--name' in sys.argv:
    print(name); sys.exit()
T = r'"((?:[^"\\]|\\.)*)"'
clean = lambda t: t.replace('\\"', '"').replace('\\$', '$')
first = s[s.index('Release("', s.index('val all')):]
nxt = first.find('Release("', 9)
first = first if nxt < 0 else first[:nxt]
_, de, en = re.match(rf'Release\({T}, {T}, {T}', first).groups()
items = re.findall(rf'Item\({T}, {T} to {T}, {T} to {T}\)', first)
assert items, 'no entries found'
print(f'## {clean(de)}\n')
for _, a, b, _, _ in items: print(f'- **{clean(a)}:** {clean(b)}')
print('\n**Installieren:** `M3E-Maps.apk` unten laden und öffnen. Sie installiert sich über die alte Version.\n\n<details><summary>English</summary>\n')
print(f'## {clean(en)}\n')
for _, _, _, a, b in items: print(f'- **{clean(a)}:** {clean(b)}')
print('\n**Install:** download `M3E-Maps.apk` below and open it. It installs over the old version.\n\n</details>')
