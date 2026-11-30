package cz.tomasjanicek.investment_tracker.domain

/**
 * Data převzatá ze sheetu "Moje portfolio akcií" (list Portfolio, A1:I14).
 *
 * [SHEET_TSV_CS] odpovídá tomu, co vznikne zkopírováním buněk ze sheetu
 * s českou lokalizací (tabulátor, desetinná čárka, sloupec G jako zobrazená hodnota vzorce).
 * [SHEET_CSV_EN] odpovídá exportu do CSV se surovými hodnotami.
 */
object SheetFixtures {

    val SHEET_TSV_CS = """
        Ticker	Název firmy	Burza	Měna	Počet kusů	Investovaná částka	Prům. nákupní cena	Datum nákupu	Poznámka
        TABAK	Philip Morris CR as	BCPP	CZK	1	17 160	17 160,00	19. 11. 2026	
        AT0000652011	ERSTE	ERSTE SMART FRAKCE	EUR	1,972	222,49	112,82	Více nákupů	
        DE0005190003	BMW	ERSTE SMART FRAKCE	EUR	3,26	189,54	58,14	Více nákupů	
        CSG	CSG	BCPP	CZK	18	5 860	325,56	Více nákupů	
        GB0002875804	BTI	ERSTE SMART FRAKCE	EUR	2,709	142,44	52,58	Více nákupů	
        US7134481081	Pepsi	ERSTE SMART FRAKCE	EUR	0,828	100,33	121,17	Více nákupů	
        US5801351017	McDonalds	ERSTE SMART FRAKCE	EUR	0,345	79,69	230,99	Více nákupů	
        DE000PAG9113	Porsche AG	ERSTE SMART FRAKCE	EUR	0,973	43,69	44,90	Více nákupů	
        DE000ENAG999	EON SE	ERSTE SMART FRAKCE	EUR	2,267	42,66	18,82	Více nákupů	Jeden obchod čeká na vypořádání
        DK0062498333	Novo Nordisk A/S Class B	ERSTE SMART FRAKCE	EUR	0,802	28,44	35,46	Více nákupů	
        DE0007664039	Volkswagen AG Pref	ERSTE SMART FRAKCE	EUR	0,427	28,31	66,30	Více nákupů	
        AT0000606306	Raiffaisen Bank International AG	ERSTE SMART FRAKCE	EUR	0,495	28,38	57,33	Více nákupů	
        DE0008404005	Allianz SE	ERSTE SMART FRAKCE	EUR	0,062	27,52	443,87	Více nákupů	
    """.trimIndent()

    val SHEET_CSV_EN = """
        Ticker,Název firmy,Burza,Měna,Počet kusů,Investovaná částka,Prům. nákupní cena,Datum nákupu,Poznámka
        TABAK,Philip Morris CR as,BCPP,CZK,1,17160,17160,2026-11-19,
        AT0000652011,ERSTE,ERSTE SMART FRAKCE,EUR,1.972,222.49,112.82454361054768,Více nákupů,
        DE0005190003,BMW,ERSTE SMART FRAKCE,EUR,3.26,189.54,58.14110429447853,Více nákupů,
        CSG,CSG,BCPP,CZK,18,5860,325.55555555555554,Více nákupů,
        GB0002875804,BTI,ERSTE SMART FRAKCE,EUR,2.709,142.44,52.580287929125134,Více nákupů,
        US7134481081,Pepsi,ERSTE SMART FRAKCE,EUR,0.828,100.33,121.17149758454107,Více nákupů,
        US5801351017,McDonalds,ERSTE SMART FRAKCE,EUR,0.345,79.69,230.9855072463768,Více nákupů,
        DE000PAG9113,Porsche AG,ERSTE SMART FRAKCE,EUR,0.973,43.69,44.902363823227134,Více nákupů,
        DE000ENAG999,EON SE,ERSTE SMART FRAKCE,EUR,2.267,42.66,18.8178209086899,Více nákupů,"Jeden obchod čeká na vypořádání"
        DK0062498333,Novo Nordisk A/S Class B,ERSTE SMART FRAKCE,EUR,0.802,28.44,35.46134663341646,Více nákupů,
        DE0007664039,Volkswagen AG Pref,ERSTE SMART FRAKCE,EUR,0.427,28.31,66.29976580796253,Více nákupů,
        AT0000606306,Raiffaisen Bank International AG,ERSTE SMART FRAKCE,EUR,0.495,28.38,57.33333333333333,Více nákupů,
        DE0008404005,Allianz SE,ERSTE SMART FRAKCE,EUR,0.062,27.52,443.8709677419355,Více nákupů,
    """.trimIndent()

    const val POSITIONS = 13
    const val INVESTED_CZK = "23020"
    const val INVESTED_EUR = "933.49"
}
