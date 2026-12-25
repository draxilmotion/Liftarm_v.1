import csv
import io

rb_data = """id,name,rgb,is_trans
0,Black,05131D,f
1,Blue,0055BF,f
2,Green,237841,f
3,Dark Turquoise,008F9B,f
4,Red,C91A09,f
5,Dark Pink,C870A0,f
6,Brown,583927,f
7,Light Gray,9BA19D,f
8,Dark Gray,6D6E5C,f
9,Light Blue,B4D2E3,f
10,Bright Green,4B9F4A,f
11,Light Turquoise,55A5AF,f
12,Salmon,F2705E,f
13,Pink,FC97AC,f
14,Yellow,F2CD37,f
15,White,FFFFFF,f
17,Light Green,C2DAB8,f
18,Light Yellow,FBE896,f
19,Tan,E4CD9E,f
20,Light Violet,C9CAE2,f
21,Glow In Dark Opaque,D4D5C9,f
22,Purple,81007B,f
23,Dark Blue-Violet,2032B0,f
25,Orange,FE8A18,f
26,Magenta,923978,f
27,Lime,BBE90B,f
28,Dark Tan,958A73,f
29,Bright Pink,E4ADC8,f
30,Medium Lavender,AC78BA,f
31,Lavender,E1D5ED,f
32,Trans-Black IR Lens,635F52,t
33,Trans-Dark Blue,0020A0,t
34,Trans-Green,84B68D,t
35,Trans-Bright Green,D9E4A7,t
36,Trans-Red,C91A09,t
40,Trans-Black,635F52,t
41,Trans-Light Blue,AEEFEC,t
42,Trans-Neon Green,F8F184,t
43,Trans-Very Lt Blue,C1DFF0,t
45,Trans-Dark Pink,DF6695,t
46,Trans-Yellow,F5CD2F,t
47,Trans-Clear,FCFCFC,t
52,Trans-Purple,A5A5CB,t
54,Trans-Neon Yellow,DAB000,t
57,Trans-Neon Orange,FF800D,t
60,Chrome Antique Brass,645A4C,f
61,Chrome Blue,6C96BF,f
62,Chrome Green,3CB371,f
63,Chrome Pink,AA4D8E,f
64,Chrome Black,1B2A34,f
68,Very Light Orange,F3CF9B,f
69,Light Purple,CD6298,f
70,Reddish Brown,582A12,f
71,Light Bluish Gray,A0A5A9,f
72,Dark Bluish Gray,6C6E68,f
73,Medium Blue,5A93DB,f
74,Medium Green,73DCA1,f
75,Speckle Black-Copper,05131D,f
76,Speckle DBGray-Silver,6C6E68,f
77,Light Pink,FECCCF,f
78,Light Flesh,F6D7B3,f
79,Milky White,FFFFFF,f
80,Metallic Silver,A5A9B4,f
81,Metallic Green,899B5F,f
82,Metallic Gold,DBAC34,f
84,Medium Dark Flesh,CC702A,f
85,Dark Purple,3F3691,f
86,Dark Flesh,7C503A,f
89,Royal Blue,4C61DB,f
92,Flesh,D09168,f
100,Light Salmon,FEBABD,f
110,Violet,4354A3,f
112,Blue-Violet,6874CA,f
114,Glitter Trans-Dark Pink,DF6695,t
115,Medium Lime,C7D23C,f
117,Glitter Trans-Clear,FFFFFF,t
118,Aqua,B3D7D1,f
120,Light Lime,D9E4A7,f
125,Light Orange,F9BA61,f
129,Glitter Trans-Purple,A5A5CB,t
132,Speckle Black-Silver,05131D,f
133,Speckle Black-Gold,05131D,f
134,Copper,AE7A59,f
135,Pearl Light Gray,9CA3A8,f
137,Metal Blue,7988A1,f
142,Pearl Light Gold,DCBC81,f
143,Trans-Medium Blue,CFE2F7,t
148,Pearl Dark Gray,575857,f
150,Pearl Very Light Gray,ABADAC,f
151,Very Light Bluish Gray,E6E3E0,f
158,Yellowish Green,DFEEA5,f
178,Flat Dark Gold,B48455,f
179,Flat Silver,898788,f
182,Trans-Orange,F08F1C,t
183,Pearl White,F2F3F2,f
191,Bright Light Orange,F8BB3D,f
212,Bright Light Blue,9FC3E9,f
216,Rust,B31004,f
226,Bright Light Yellow,FFF03A,f
230,Trans-Pink,E4ADC8,t
232,Sky Blue,7DBFDD,f
236,Trans-Light Purple,96709F,t
272,Dark Blue,0A3463,f
288,Dark Green,184632,f
294,Glow In Dark Trans,BDC6AD,t
297,Pearl Gold,AA7F2E,f
308,Dark Brown,352100,f
313,Maersk Blue,3592C3,f
320,Dark Red,720E0F,f
321,Dark Azure,078BC9,f
322,Medium Azure,36AEBF,f
323,Light Aqua,ADC3C0,f
326,Olive Green,9B9A5A,f
334,Chrome Gold,BBA53D,f
335,Sand Red,D67572,f
351,Medium Dark Pink,F785B1,f
366,Earth Orange,FA9C1C,f
373,Sand Purple,845E84,f
378,Sand Green,A0BCAC,f
379,Sand Blue,6074A1,f
383,Chrome Silver,E0E0E0,f
450,Fabuland Brown,B67B50,f
462,Medium Orange,FFA70B,f
484,Dark Orange,A95500,f
503,Very Light Gray,E6E3DA,f
1000,Glow in Dark White,D9D9D9,f
1001,Medium Violet,9391E4,f
1002,Glitter Trans-Neon Green,C0F500,t
1003,Glitter Trans-Light Blue,68BCC5,t
1004,Trans-Flame Yellowish Orange,FCB76D,t
1005,Trans-Fire Yellow,FBE890,t
1006,Trans-Light Royal Blue,B4D4F7,t
1007,Reddish Lilac,8E5597,f
1008,Vintage Blue,039CBD,f
1009,Vintage Green,1E601E,f
1010,Vintage Red,CA1F08,f
1011,Vintage Yellow,F3C305,f
1012,Fabuland Orange,EF9121,f
1013,Modulex White,F4F4F4,f
1014,Modulex Light Bluish Gray,AfB5C7,f
1015,Modulex Light Gray,9C9C9C,f
1016,Modulex Charcoal Gray,595D60,f
1017,Modulex Tile Gray,6B5A5A,f
1018,Modulex Black,4D4C52,f
1019,Modulex Tile Brown,330000,f
1020,Modulex Terracotta,5C5030,f
1021,Modulex Brown,907450,f
1022,Modulex Buff,DEC69C,f
1023,Modulex Red,B52C20,f
1024,Modulex Pink Red,F45C40,f
1025,Modulex Orange,F47B30,f
1026,Modulex Light Orange,F7AD63,f
1027,Modulex Light Yellow,FFE371,f
1028,Modulex Ochre Yellow,FED557,f
1029,Modulex Lemon,BDC618,f
1030,Modulex Pastel Green,7DB538,f
1031,Modulex Olive Green,7C9051,f
1032,Modulex Aqua Green,27867E,f
1033,Modulex Teal Blue,467083,f
1034,Modulex Tile Blue,0057A6,f
1035,Modulex Medium Blue,61AFFF,f
1036,Modulex Pastel Blue,68AECE,f
1037,Modulex Violet,BD7D85,f
1038,Modulex Pink,F785B1,f
1039,Modulex Clear,FFFFFF,f
1040,Modulex Foil Dark Gray,595D60,f
1041,Modulex Foil Light Gray,9C9C9C,f
1042,Modulex Foil Dark Green,006400,f
1043,Modulex Foil Light Green,7DB538,f
1044,Modulex Foil Dark Blue,0057A6,f
1045,Modulex Foil Light Blue,68AECE,f
1046,Modulex Foil Violet,4B0082,f
1047,Modulex Foil Red,8B0000,f
1048,Modulex Foil Yellow,FED557,f
1049,Modulex Foil Orange,F7AD63,f
1050,Coral,FF698F,f
1051,Pastel Blue,5AC4DA,f
1052,Glitter Trans-Orange,F08F1C,t
1053,Trans-Blue Opal,68BCC5,t
1054,Trans-Medium Reddish Violet Opal,CE1D9B,t
1055,Trans-Clear Opal,FCFCFC,t
1056,Trans-Brown Opal,583927,t
1057,Trans-Light Bright Green,C9E788,t
1058,Trans-Light Green,94E5AB,t
9999,[No Color/Any Color],05131D,f"""

bl_data = """Color Name,BrickLink ID,LEGO ID
White,1,1
Very Light Gray,49,103
Very Light Bluish Gray,99,208
Light Gray,9,2
Light Bluish Gray,86,194
Dark Gray,10,27
Dark Bluish Gray,85,199
Black,11,26
Dark Red,59,154
Red,5,21
Reddish Orange,167,402
Dark Salmon,231,123
Salmon,25,101
Coral,220,353
Light Salmon,26,100
Sand Red,58,153
Dark Brown,120,308
Umber,168,423
Brown,8,25
Reddish Brown,88,192
Light Brown,91,217
Medium Brown,240,370
Fabuland Brown,106,4
Dark Tan,69,138
Tan,2,5
Light Nougat,90,283
Medium Tan,241,371
Nougat,28,18
Medium Nougat,150,312
Dark Nougat,225,128
Sienna,169,422
Fabuland Orange,160,19
Earth Orange,29,12
Dark Orange,68,38
Rust,27,216
Neon Orange,165,133
Orange,4,106
Medium Orange,31,105
Light Orange,32,121
Bright Light Orange,110,191
Warm Yellowish Orange,172,225
Very Light Orange,96,36
Dark Yellow,161,180
Ochre Yellow,173,424
Yellow,3,24
Light Yellow,33,3
Bright Light Yellow,103,226
Neon Yellow,236,368
Lemon,171,15
Neon Green,166,134
Light Lime,35,120
Yellowish Green,158,326
Medium Lime,76,115
Lime,34,119
Fabuland Lime,248,14
Olive Green,155,330
Dark Olive Green,242,144
Dark Green,80,141
Green,6,28
Bright Green,36,37
Medium Green,37,29
Light Green,38,6
Sand Green,48,151
Dark Turquoise,39,107
Light Turquoise,40,116
Aqua,41,118
Light Aqua,152,323
Dark Blue,63,140
Blue,7,23
Dark Azure,153,321
Little Robots Blue,247,188
Maersk Blue,72,11
Medium Azure,156,322
Sky Blue,87,232
Medium Blue,42,102
Bright Light Blue,105,212
Light Blue,62,45
Sand Blue,55,135
Dark Royal Blue,109,196
Violet,43,110
Royal Blue (Old Blue-Violet),97,195
Lilac,245,219
Blue Violet,174,431
Medium Violet,73,112
Light Lilac,246,220
Light Violet,44,39
Dark Purple,89,268
Purple,24,104
Light Purple,93,198
Medium Lavender,157,324
Lavender,154,325
Clikits Lavender,227,218
Sand Purple,54,136
Magenta,71,124
Dark Pink,47,221
Bright Pink,104,222
Pink,23,9
Rose Pink,56,17
Warm Pink,175,430
Medium Dark Pink,94,16
Trans-Clear,12,40
Trans-Brown,13,111
Trans-Black,251,375
Trans-Red,17,41
Trans-Neon Orange,18,47
Trans-Orange,98,182
Trans-Light Orange,164,231
Trans-Neon Yellow,121,157
Trans-Yellow,19,44
Trans-Neon Green,16,49
Trans-Bright Green,108,311
Trans-Light Green,221,285
Trans-Light Bright Green,226,227
Trans-Green,20,48
Trans-Dark Blue,14,43
Trans-Medium Blue,74,143
Trans-Light Blue,15,42
Trans-Aqua,113,229
Trans-Light Purple,114,284
Trans-Medium Purple,234,236
Trans-Purple,51,126
Trans-Dark Pink,50,113
Trans-Pink,107,230
Chrome Gold,21,310
Chrome Silver,22,309
Chrome Antique Brass,57,null
Chrome Black,122,null
Chrome Blue,52,null
Chrome Green,64,null
Chrome Pink,82,null
Pearl White,83,183
Pearl Very Light Gray,119,150
Pearl Light Gray,66,131
Flat Silver,95,315
Bionicle Silver,239,179
Pearl Dark Gray,77,316
Pearl Black,244,149
Pearl Light Gold,61,127
Pearl Gold,115,297
Reddish Gold,235,189
Bionicle Gold,238,178
Flat Dark Gold,81,147
Reddish Copper,249,346
Copper,84,139
Bionicle Copper,237,176
Pearl Brown,255,187
Pearl Red,252,184
Pearl Green,253,186
Pearl Blue,254,185
Pearl Sand Blue,78,145
Pearl Sand Purple,243,146
Satin Trans-Clear,228,360
Satin Trans-Brown,229,363
Satin Trans-Yellow,170,376
Satin Trans-Bright Green,233,367
Satin Trans-Light Blue,223,362
Satin Trans-Dark Blue,232,366
Satin Trans-Purple,230,365
Satin Trans-Dark Pink,224,364
Metallic Silver,67,336
Metallic Green,70,200
Metallic Gold,65,335
Metallic Copper,250,300
Milky White,60,20
Glow In Dark White,159,329
Glow In Dark Opaque,46,50
Glow In Dark Trans,118,294
Glitter Trans-Clear,101,117
Glitter Trans-Orange,222,341
Glitter Trans-Neon Green,163,339
Glitter Trans-Light Blue,162,302
Glitter Trans-Purple,102,129
Glitter Trans-Dark Pink,100,114
Speckle Black-Silver,111,304
Speckle Black-Gold,151,305
Speckle Black-Copper,116,306
Speckle DBGray-Silver,117,304
Mx White,123,1
Mx Foil Light Gray,211,83
Mx Light Gray,125,2
Mx Light Bluish Gray,124,32
Mx Tile Gray,127,07
Mx Foil Dark Gray,210,82
Mx Charcoal Gray,126,40
Mx Black,128,3
Mx Foil Red,217,89
Mx Red,129,13
Mx Pink Red,130,33
Mx Tile Brown,131,54
Mx Brown,132,9
Mx Terracotta,134,4
Mx Buff,133,5
Mx Orange,135,12
Mx Foil Orange,219,91
Mx Light Orange,136,39
Mx Ochre Yellow,138,6
Mx Lemon,139,15
Mx Light Yellow,137,35
Mx Foil Yellow,218,90
Mx Pastel Green,141,14
Mx Foil Light Green,213,85
Mx Olive Green,140,7
Mx Foil Dark Green,212,84
Mx Aqua Green,142,34
Mx Foil Light Blue,215,87
Mx Foil Dark Blue,214,86
Mx Teal Blue,146,8
Mx Tile Blue,143,08
Mx Medium Blue,144,38
Mx Pastel Blue,145,11
Mx Foil Violet,216,88
Mx Violet,147,37
Mx Pink,148,16
Mx Clear,149,10"""

def get_category(name, is_trans):
    name = name.lower()
    if "trans-" in name or is_trans == 't': return "Transparent"
    if "chrome" in name: return "Chrome"
    if "pearl" in name: return "Pearl"
    if "metallic" in name: return "Metallic"
    if "glitter" in name: return "Glitter"
    if "speckle" in name: return "Speckle"
    if "modulex" in name or name.startswith("mx "): return "Modulex"
    if "satin" in name: return "Satin"
    if "glow" in name or "milky" in name: return "Milky"
    return "Solid"

def clean_name(name):
    name = name.lower()
    name = name.replace("flesh", "nougat")
    name = name.replace("medium stone grey", "light bluish gray")
    name = name.replace("dark stone grey", "dark bluish gray")
    name = name.replace("light stone grey", "very light bluish gray")
    name = name.replace("vibrant coral", "coral")
    name = name.replace("bright yellow", "yellow")
    name = name.replace("bright blue", "blue")
    name = name.replace("bright red", "red")
    name = name.replace("bright green", "green")
    name = name.replace("aqua (light aqua)", "light aqua")
    name = name.replace("mx ", "modulex ")
    return name.strip()

rb_reader = csv.DictReader(io.StringIO(rb_data))
bl_reader = csv.DictReader(io.StringIO(bl_data))

bl_map = {}
for row in bl_reader:
    name = clean_name(row["Color Name"])
    bl_map[name] = (row["BrickLink ID"], row["LEGO ID"])

results = []
for row in rb_reader:
    name = row["name"]
    c_name = clean_name(name)

    bl_id = "null"
    lego_id = "null"

    if c_name in bl_map:
        bl_id, lego_id = bl_map[c_name]
    else:
        # Try fuzzy match for Trans
        if name.startswith("Trans-"):
            alt_name = name.replace("Trans-", "Transparent ")
            if clean_name(alt_name) in bl_map:
                bl_id, lego_id = bl_map[clean_name(alt_name)]

    if bl_id == "N/A" or bl_id == "": bl_id = "null"
    if lego_id == "N/A" or lego_id == "": lego_id = "null"

    category = get_category(name, row["is_trans"])

    results.append(f'    ColorSystemItem(rbId = {row["id"]}, name = "{name}", rgb = "{row["rgb"]}", blId = {bl_id}, legoId = {lego_id}, category = "{category}")')

print("val ColorDatabase = listOf(")
print(",\n".join(results))
print(")")
