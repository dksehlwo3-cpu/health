package com.sanggi.shealth.data

import com.sanggi.shealth.model.DiagramType
import com.sanggi.shealth.model.EquipmentType
import com.sanggi.shealth.model.Exercise
import com.sanggi.shealth.model.MuscleCategory
import com.sanggi.shealth.model.PainArea

object ExerciseCatalog {
    val all: List<Exercise> = listOf(
        // ================= 가슴 (CHEST) =================
        Exercise(
            id = "chest_press_machine",
            nameKo = "체스트 프레스 머신",
            nameEn = "CHEST PRESS",
            category = MuscleCategory.CHEST,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("CHEST PRESS", "VERTICAL CHEST", "BENCH PRESS MACHINE", "CHEST"),
            setupTipKo = "의자 높이는 손잡이가 가슴(젖꼭지) 중앙 높이에 오도록 조절하세요.",
            formCues = listOf(
                "1. 가슴을 살짝 펴고 어깨가 앞으로 말리지 않게 등받이에 붙입니다.",
                "2. 밀 때 숨을 '후~' 내쉬고, 돌아올 때 천천히 버티며 마십니다.",
                "3. 팔꿈치가 어깨보다 너무 높이 들리지 않게(약 45도) 유지하세요."
            ),
            diagramType = DiagramType.CHEST_PRESS,
            defaultSets = 3,
            repMin = 8,
            repMax = 12,
            defaultRestSec = 90,
            weightBodyRatioMale = 0.35f,
            weightBodyRatioFemale = 0.20f,
            weightStepKg = 5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("pec_deck_fly", "dumbbell_chest_press", "cable_chest_fly")
        ),
        Exercise(
            id = "pec_deck_fly",
            nameKo = "펙 덱 플라이 (버터플라이)",
            nameEn = "PEC DECK FLY",
            category = MuscleCategory.CHEST,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("PEC DECK", "PECTORAL", "BUTTERFLY", "CHEST FLY", "FLY"),
            setupTipKo = "손잡이나 팔꿈치 패드가 가슴 중앙 높이에 맞도록 의자를 맞추세요.",
            formCues = listOf(
                "1. 팔꿈치를 살짝 구부린 채 큰 나무를 껴안듯 앞으로 모읍니다.",
                "2. 손목이 꺾이지 않게 팔꿈치로 민다는 느낌으로 진행하세요.",
                "3. 모을 때 숨을 내쉬고, 벌릴 때 어깨가 아프지 않은 선까지만 엽니다."
            ),
            diagramType = DiagramType.PEC_DECK,
            defaultSets = 3,
            repMin = 10,
            repMax = 15,
            defaultRestSec = 75,
            weightBodyRatioMale = 0.28f,
            weightBodyRatioFemale = 0.15f,
            weightStepKg = 5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("chest_press_machine", "cable_chest_fly")
        ),
        Exercise(
            id = "incline_chest_press",
            nameKo = "인클라인 체스트 프레스 머신",
            nameEn = "INCLINE CHEST PRESS",
            category = MuscleCategory.CHEST,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("INCLINE CHEST", "INCLINE PRESS", "UPPER CHEST"),
            setupTipKo = "등받이에 엉덩이와 등을 딱 붙이고 손잡이가 윗가슴 높이에 오게 조절하세요.",
            formCues = listOf(
                "1. 목에 힘이 들어가지 않게 턱을 살짝 당기고 시선은 정면을 봅니다.",
                "2. 밀어낼 때 손목이 뒤로 꺾이지 않도록 주먹을 세워 잡으세요.",
                "3. 밀며 호흡을 내쉬고, 2초 동안 천천히 내리며 가슴 위쪽을 늘립니다."
            ),
            diagramType = DiagramType.INCLINE_PRESS,
            defaultSets = 3,
            repMin = 8,
            repMax = 12,
            defaultRestSec = 90,
            weightBodyRatioMale = 0.30f,
            weightBodyRatioFemale = 0.18f,
            weightStepKg = 5f,
            cautionFor = setOf(PainArea.SHOULDER),
            alternativeIds = listOf("chest_press_machine", "pec_deck_fly")
        ),
        Exercise(
            id = "cable_chest_fly",
            nameKo = "케이블 체스트 플라이",
            nameEn = "CABLE FLY",
            category = MuscleCategory.CHEST,
            equipmentType = EquipmentType.CABLE,
            keywordsEn = listOf("CABLE", "CROSSOVER", "DUAL PULLEY"),
            setupTipKo = "도르래를 어깨 높이로 맞추고 한 발 앞으로 내디뎌 몸을 고정하세요.",
            formCues = listOf(
                "1. 허리가 과하게 꺾이지 않게 배에 살짝 힘을 줍니다.",
                "2. 배꼽 앞쪽을 향해 두 손을 반원 그리듯 모아 줍니다.",
                "3. 손목에 무리가 가지 않게 가벼운 무게로 12~15회 반복하세요."
            ),
            diagramType = DiagramType.PEC_DECK,
            defaultSets = 3,
            repMin = 10,
            repMax = 15,
            defaultRestSec = 75,
            weightBodyRatioMale = 0.14f,
            weightBodyRatioFemale = 0.08f,
            weightStepKg = 2.5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("pec_deck_fly", "chest_press_machine")
        ),
        Exercise(
            id = "dumbbell_chest_press",
            nameKo = "덤벨 체스트 프레스 (뉴트럴 그립)",
            nameEn = "DUMBBELL PRESS",
            category = MuscleCategory.CHEST,
            equipmentType = EquipmentType.DUMBBELL,
            keywordsEn = listOf("DUMBBELL", "BENCH"),
            setupTipKo = "손바닥이 서로 마주 보게(11자 그립) 잡으면 어깨와 손목이 훨씬 편합니다.",
            formCues = listOf(
                "1. 발바닥을 바닥에 단단히 붙이고 엉덩이와 등을 벤치에 고정합니다.",
                "2. 팔꿈치를 옆구리 쪽으로 45도 내려 어깨 부담을 줄입니다.",
                "3. 위로 밀 때 숨을 내쉬며 팔을 완전히 뻗기 직전까지 밉니다."
            ),
            diagramType = DiagramType.CHEST_PRESS,
            defaultSets = 3,
            repMin = 10,
            repMax = 12,
            defaultRestSec = 90,
            weightBodyRatioMale = 0.12f,
            weightBodyRatioFemale = 0.07f,
            weightStepKg = 2f,
            cautionFor = setOf(PainArea.WRIST),
            alternativeIds = listOf("chest_press_machine", "pec_deck_fly")
        ),

        // ================= 등 (BACK) =================
        Exercise(
            id = "lat_pulldown",
            nameKo = "랫 풀다운 머신",
            nameEn = "LAT PULLDOWN",
            category = MuscleCategory.BACK,
            equipmentType = EquipmentType.CABLE,
            keywordsEn = listOf("LAT PULLDOWN", "PULL DOWN", "PULLEY", "LAT"),
            setupTipKo = "무릎 패드를 허벅지에 꽉 끼게 내려서 몸이 들리지 않게 고정하세요.",
            formCues = listOf(
                "1. 바를 어깨보다 살짝 넓게 잡고, 가슴을 천장 쪽으로 살짝 듭니다.",
                "2. 팔이 아니라 '팔꿈치를 옆구리로 내린다'는 느낌으로 쇄골 앞까지 당깁니다.",
                "3. 목을 앞으로 빼지 말고, 손목은 꺾지 않고 걸어만 쥐세요."
            ),
            diagramType = DiagramType.LAT_PULLDOWN,
            defaultSets = 3,
            repMin = 8,
            repMax = 12,
            defaultRestSec = 90,
            weightBodyRatioMale = 0.42f,
            weightBodyRatioFemale = 0.25f,
            weightStepKg = 5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("seated_cable_row", "chest_supported_row")
        ),
        Exercise(
            id = "seated_cable_row",
            nameKo = "시티드 케이블 로우 (패러렐 그립)",
            nameEn = "SEATED ROW",
            category = MuscleCategory.BACK,
            equipmentType = EquipmentType.CABLE,
            keywordsEn = listOf("SEATED ROW", "LOW ROW", "CABLE ROW", "ROW"),
            setupTipKo = "손바닥이 마주 보는 좁은 손잡이(V바)를 쓰면 손목과 어깨가 편안합니다.",
            formCues = listOf(
                "1. 허리를 곧게 펴고 무릎을 살짝 굽힌 상태에서 배꼽 쪽으로 당깁니다.",
                "2. 반동으로 상체를 뒤로 젖히지 말고, 등(날개뼈)을 조이는 데 집중하세요.",
                "3. 당길 때 숨을 내쉬고, 목과 승모근이 올라가지 않게 어깨를 내립니다."
            ),
            diagramType = DiagramType.SEATED_ROW,
            defaultSets = 3,
            repMin = 8,
            repMax = 12,
            defaultRestSec = 90,
            weightBodyRatioMale = 0.40f,
            weightBodyRatioFemale = 0.25f,
            weightStepKg = 5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("chest_supported_row", "lat_pulldown")
        ),
        Exercise(
            id = "chest_supported_row",
            nameKo = "체스트 서포티드 로우 머신",
            nameEn = "MACHINE ROW",
            category = MuscleCategory.BACK,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("CHEST SUPPORTED", "CONVERGING ROW", "SEATED ROW MACHINE", "ISO ROW"),
            setupTipKo = "가슴 패드 위치를 맞춰 팔을 뻗었을 때 손잡이가 편히 잡히도록 조절하세요.",
            formCues = listOf(
                "1. 가슴을 패드에 기대어 허리 부담 없이 등 근육에만 집중합니다.",
                "2. 뉴트럴 그립(손바닥 마주 보기)을 잡으면 손목 통증 예방에 좋습니다.",
                "3. 팔꿈치를 뒤로 쭉 빼며 숨을 내쉬고 천천히 돌아옵니다."
            ),
            diagramType = DiagramType.SEATED_ROW,
            defaultSets = 3,
            repMin = 8,
            repMax = 12,
            defaultRestSec = 90,
            weightBodyRatioMale = 0.40f,
            weightBodyRatioFemale = 0.25f,
            weightStepKg = 5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("seated_cable_row", "lat_pulldown")
        ),
        Exercise(
            id = "assisted_pullup",
            nameKo = "어시스트 풀업 머신",
            nameEn = "ASSISTED PULL UP",
            category = MuscleCategory.BACK,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("ASSISTED", "PULL UP", "CHIN UP", "DIP"),
            setupTipKo = "초보자는 내 체중의 50~60% 정도 무게를 보조 핀에 꽂고 가볍게 시작하세요.",
            formCues = listOf(
                "1. 무릎 패드에 안정적으로 올라탄 뒤 어깨를 아래로 내려 둡니다.",
                "2. 가슴이 바에 닿는다는 느낌으로 올라가고 천천히 내려옵니다.",
                "3. 어깨나 목이 뻐근하면 즉시 랫 풀다운으로 교체하세요."
            ),
            diagramType = DiagramType.LAT_PULLDOWN,
            defaultSets = 3,
            repMin = 8,
            repMax = 12,
            defaultRestSec = 90,
            weightBodyRatioMale = 0.45f,
            weightBodyRatioFemale = 0.55f,
            weightStepKg = 5f,
            cautionFor = setOf(PainArea.SHOULDER, PainArea.NECK),
            alternativeIds = listOf("lat_pulldown", "chest_supported_row")
        ),

        // ================= 어깨 (SHOULDER) =================
        Exercise(
            id = "lateral_raise_machine",
            nameKo = "사이드 레터럴 레이즈 머신",
            nameEn = "LATERAL RAISE MACHINE",
            category = MuscleCategory.SHOULDER,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("LATERAL RAISE", "DELTOID", "SHOULDER RAISE"),
            setupTipKo = "팔꿈치 패드와 어깨 관절 높이가 일직선이 되도록 의자를 맞추세요.",
            formCues = listOf(
                "1. 손에 힘을 빼고 팔꿈치로 패드를 옆으로 밀어 올립니다.",
                "2. 목(승모근)이 따라 올라가지 않도록 어깨를 아래로 내린 채 진행하세요.",
                "3. 어깨 높이(90도)까지만 올리고 천천히 내립니다."
            ),
            diagramType = DiagramType.LATERAL_RAISE,
            defaultSets = 3,
            repMin = 12,
            repMax = 15,
            defaultRestSec = 60,
            weightBodyRatioMale = 0.18f,
            weightBodyRatioFemale = 0.10f,
            weightStepKg = 2.5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("dumbbell_lateral_raise", "cable_face_pull")
        ),
        Exercise(
            id = "dumbbell_lateral_raise",
            nameKo = "덤벨 사이드 레터럴 레이즈",
            nameEn = "DUMBBELL LATERAL RAISE",
            category = MuscleCategory.SHOULDER,
            equipmentType = EquipmentType.DUMBBELL,
            keywordsEn = listOf("DUMBBELL", "LATERAL"),
            setupTipKo = "초보자는 양손 2~4kg 가벼운 덤벨로 시작하는 게 목/어깨 보호에 좋습니다.",
            formCues = listOf(
                "1. 상체를 살짝(10도) 앞으로 숙이고 팔을 옆으로 들어 올립니다.",
                "2. 손목이 꺾이지 않게 손등이 살짝 위를 향한 상태를 유지하세요.",
                "3. 귀와 어깨가 멀어지게 유지하며 반동 없이 천천히 내립니다."
            ),
            diagramType = DiagramType.LATERAL_RAISE,
            defaultSets = 3,
            repMin = 12,
            repMax = 15,
            defaultRestSec = 60,
            weightBodyRatioMale = 0.04f,
            weightBodyRatioFemale = 0.025f,
            weightStepKg = 1f,
            cautionFor = setOf(PainArea.NECK),
            alternativeIds = listOf("lateral_raise_machine", "cable_face_pull")
        ),
        Exercise(
            id = "shoulder_press_machine",
            nameKo = "숄더 프레스 머신 (뉴트럴 그립)",
            nameEn = "SHOULDER PRESS",
            category = MuscleCategory.SHOULDER,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("SHOULDER PRESS", "OVERHEAD PRESS", "DELT PRESS"),
            setupTipKo = "손잡이가 귀 아래(턱 옆) 높이에 오도록 의자를 맞추고, 가능하면 뉴트럴(11자) 손잡이를 잡으세요.",
            formCues = listOf(
                "1. 허리가 등받이에서 뜨지 않게 배에 힘을 살짝 줍니다.",
                "2. 팔꿈치가 몸보다 너무 뒤로 빠지지 않게 살짝 앞으로 둡니다.",
                "3. 어깨 통증이 느껴지면 무리하지 말고 레터럴 레이즈로 교체하세요."
            ),
            diagramType = DiagramType.SHOULDER_PRESS,
            defaultSets = 3,
            repMin = 8,
            repMax = 12,
            defaultRestSec = 90,
            weightBodyRatioMale = 0.25f,
            weightBodyRatioFemale = 0.14f,
            weightStepKg = 5f,
            cautionFor = setOf(PainArea.SHOULDER, PainArea.NECK),
            alternativeIds = listOf("lateral_raise_machine", "cable_face_pull")
        ),
        Exercise(
            id = "cable_face_pull",
            nameKo = "케이블 페이스 풀 (어깨·목 교정)",
            nameEn = "FACE PULL",
            category = MuscleCategory.SHOULDER,
            equipmentType = EquipmentType.CABLE,
            keywordsEn = listOf("FACE PULL", "ROPE", "REAR DELT"),
            setupTipKo = "도르래를 눈 높이에 맞추고 로프(줄) 손잡이를 걸어 한 걸음 물러서세요.",
            formCues = listOf(
                "1. 손잡이를 이마·귀 옆쪽으로 당기며 팔꿈치를 뒤로 벌립니다.",
                "2. 라운드 숄더와 목 뻐근함 완화에 매우 좋은 운동입니다.",
                "3. 가벼운 무게로 등 뒤쪽 조임과 호흡에 집중하세요."
            ),
            diagramType = DiagramType.FACE_PULL,
            defaultSets = 3,
            repMin = 12,
            repMax = 15,
            defaultRestSec = 60,
            weightBodyRatioMale = 0.18f,
            weightBodyRatioFemale = 0.12f,
            weightStepKg = 2.5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("reverse_pec_deck", "lateral_raise_machine")
        ),
        Exercise(
            id = "reverse_pec_deck",
            nameKo = "리버스 펙 덱 (후면 어깨)",
            nameEn = "REAR DELT FLY",
            category = MuscleCategory.SHOULDER,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("REAR DELT", "REVERSE FLY", "PEC DECK"),
            setupTipKo = "가슴을 패드에 대고 앉아 손잡이가 어깨 높이에 맞도록 의자를 조절하세요.",
            formCues = listOf(
                "1. 손목에 힘을 빼고 손등 쪽으로 뒤로 밀어낸다는 느낌으로 벌립니다.",
                "2. 목이 솟아오르지 않게 어깨를 아래로 내린 채로 움직이세요.",
                "3. 등 위쪽과 어깨 뒤쪽에 뻐근한 자극이 오면 정확합니다."
            ),
            diagramType = DiagramType.FACE_PULL,
            defaultSets = 3,
            repMin = 12,
            repMax = 15,
            defaultRestSec = 60,
            weightBodyRatioMale = 0.22f,
            weightBodyRatioFemale = 0.13f,
            weightStepKg = 5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("cable_face_pull", "lateral_raise_machine")
        ),

        // ================= 하체 (LEG) =================
        Exercise(
            id = "leg_press",
            nameKo = "레그 프레스 머신",
            nameEn = "LEG PRESS",
            category = MuscleCategory.LEG,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("LEG PRESS", "SEATED LEG PRESS", "45 LEG PRESS"),
            setupTipKo = "발을 발판 중앙에 어깨너비로 두고, 무릎이 가슴에 닿기 직전까지 굽혀지게 의자를 맞추세요.",
            formCues = listOf(
                "1. 허리와 엉덩이가 시트에서 절대 뜨지 않게 딱 붙이고 밉니다.",
                "2. 다리를 쭉 폈을 때 무릎 관절을 완전히 잠그지(과신전) 마세요.",
                "3. 밀 때 숨을 내쉬고, 손잡이를 꽉 잡아 몸이 밀리지 않게 합니다."
            ),
            diagramType = DiagramType.LEG_PRESS,
            defaultSets = 3,
            repMin = 10,
            repMax = 12,
            defaultRestSec = 105,
            weightBodyRatioMale = 0.80f,
            weightBodyRatioFemale = 0.55f,
            weightStepKg = 5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("leg_extension", "hip_abduction")
        ),
        Exercise(
            id = "leg_extension",
            nameKo = "레그 익스텐션 (허벅지 앞)",
            nameEn = "LEG EXTENSION",
            category = MuscleCategory.LEG,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("LEG EXTENSION", "QUADS"),
            setupTipKo = "무릎 뒤쪽이 의자 끝에 딱 걸치고, 발목 패드가 발목 바로 위 정강이에 오도록 맞추세요.",
            formCues = listOf(
                "1. 엉덩이를 시트에 붙이고 반동 없이 허벅지 앞 힘으로 다리를 핍니다.",
                "2. 올린 뒤 1초 살짝 멈추고 천천히 내리면 자극이 훨씬 좋습니다.",
                "3. 무릎 통증이 있다면 각도를 끝까지 펴지 말고 가벼운 무게로 하세요."
            ),
            diagramType = DiagramType.LEG_EXTENSION,
            defaultSets = 3,
            repMin = 12,
            repMax = 15,
            defaultRestSec = 75,
            weightBodyRatioMale = 0.35f,
            weightBodyRatioFemale = 0.22f,
            weightStepKg = 5f,
            cautionFor = setOf(PainArea.KNEE),
            alternativeIds = listOf("leg_press", "leg_curl")
        ),
        Exercise(
            id = "leg_curl",
            nameKo = "시티드 레그 컬 (허벅지 뒤)",
            nameEn = "LEG CURL",
            category = MuscleCategory.LEG,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("LEG CURL", "SEATED LEG CURL", "HAMSTRING"),
            setupTipKo = "허벅지 위 고정 패드를 꽉 눌러 다리가 뜨지 않게 고정하세요.",
            formCues = listOf(
                "1. 발뒤꿈치를 엉덩이 쪽으로 강하게 당기며 숨을 내쉽니다.",
                "2. 돌아갈 때 툭 풀리지 않게 2초간 버티며 천천히 펴세요.",
                "3. 허리와 무릎 부담이 거의 없어 초보자에게 아주 안전한 하체 운동입니다."
            ),
            diagramType = DiagramType.LEG_CURL,
            defaultSets = 3,
            repMin = 12,
            repMax = 15,
            defaultRestSec = 75,
            weightBodyRatioMale = 0.35f,
            weightBodyRatioFemale = 0.22f,
            weightStepKg = 5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("leg_press", "hip_abduction")
        ),
        Exercise(
            id = "hip_abduction",
            nameKo = "힙 어브덕션 머신 (엉덩이·골반)",
            nameEn = "HIP ABDUCTION",
            category = MuscleCategory.LEG,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("ABDUCTION", "ADDUCTION", "HIP", "GLUTE"),
            setupTipKo = "등을 등받이에 기대고 패드가 무릎 바깥쪽에 닿게 다리를 모은 상태로 시작하세요.",
            formCues = listOf(
                "1. 무릎을 양옆으로 천천히 벌렸다가 버티며 모읍니다.",
                "2. 무릎이나 허리 관절 부담 없이 엉덩이 옆 라인을 잡기 좋습니다.",
                "3. 허리가 꺾이지 않게 호흡을 일정하게 유지하세요."
            ),
            diagramType = DiagramType.HIP_ABDUCTION,
            defaultSets = 3,
            repMin = 12,
            repMax = 15,
            defaultRestSec = 60,
            weightBodyRatioMale = 0.45f,
            weightBodyRatioFemale = 0.35f,
            weightStepKg = 5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("leg_curl", "leg_press")
        ),

        // ================= 팔 · 코어 (ARM_CORE) =================
        Exercise(
            id = "bicep_curl_machine",
            nameKo = "암 컬 머신 (이두)",
            nameEn = "BICEP CURL MACHINE",
            category = MuscleCategory.ARM_CORE,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("ARM CURL", "BICEP CURL", "PREACHER CURL"),
            setupTipKo = "겨드랑이가 패드 위쪽에 편히 걸치도록 의자 높이를 조절하세요.",
            formCues = listOf(
                "1. 팔꿈치를 패드에 고정한 채 손목을 일자로 유지하며 당깁니다.",
                "2. 어깨가 앞으로 말리지 않게 가슴을 펴고 진행하세요.",
                "3. 손목이 뻐근하면 그립을 꽉 쥐지 말고 가볍게 감싸 쥐세요."
            ),
            diagramType = DiagramType.BICEP_CURL,
            defaultSets = 3,
            repMin = 10,
            repMax = 12,
            defaultRestSec = 60,
            weightBodyRatioMale = 0.22f,
            weightBodyRatioFemale = 0.12f,
            weightStepKg = 2.5f,
            cautionFor = setOf(PainArea.WRIST),
            alternativeIds = listOf("cable_hammer_curl", "tricep_pushdown")
        ),
        Exercise(
            id = "cable_hammer_curl",
            nameKo = "케이블 로프 해머 컬 (손목 편한 팔운동)",
            nameEn = "ROPE HAMMER CURL",
            category = MuscleCategory.ARM_CORE,
            equipmentType = EquipmentType.CABLE,
            keywordsEn = listOf("HAMMER CURL", "ROPE CURL", "CABLE CURL"),
            setupTipKo = "케이블 도르래를 맨 아래로 내리고 로프(줄) 손잡이를 엄지가 위를 보게 잡으세요.",
            formCues = listOf(
                "1. 손목이 회전하지 않는 중립 그립이라 손목 통증이 적습니다.",
                "2. 팔꿈치를 옆구리에 붙인 채 위아래로만 움직이세요.",
                "3. 올릴 때 숨을 내쉬고 천천히 내립니다."
            ),
            diagramType = DiagramType.BICEP_CURL,
            defaultSets = 3,
            repMin = 10,
            repMax = 15,
            defaultRestSec = 60,
            weightBodyRatioMale = 0.20f,
            weightBodyRatioFemale = 0.12f,
            weightStepKg = 2.5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("bicep_curl_machine", "tricep_pushdown")
        ),
        Exercise(
            id = "tricep_pushdown",
            nameKo = "케이블 로프 푸시다운 (팔 뒤쪽)",
            nameEn = "TRICEP PUSHDOWN",
            category = MuscleCategory.ARM_CORE,
            equipmentType = EquipmentType.CABLE,
            keywordsEn = listOf("TRICEP", "PUSH DOWN", "PUSHDOWN", "ROPE"),
            setupTipKo = "도르래를 맨 위로 올리고 로프(줄)를 잡아 팔꿈치를 옆구리에 딱 붙이세요.",
            formCues = listOf(
                "1. 팔꿈치 위치는 고정하고 아래팔만 펴면서 로프를 양옆으로 살짝 벌립니다.",
                "2. 손목이 꺾이지 않게 주먹과 팔뚝을 일직선으로 유지하세요.",
                "3. 어깨가 으쓱 올라가지 않게 목에 힘을 빼고 호흡하세요."
            ),
            diagramType = DiagramType.TRICEP_PUSHDOWN,
            defaultSets = 3,
            repMin = 10,
            repMax = 15,
            defaultRestSec = 60,
            weightBodyRatioMale = 0.22f,
            weightBodyRatioFemale = 0.14f,
            weightStepKg = 2.5f,
            cautionFor = emptySet(),
            alternativeIds = listOf("cable_hammer_curl", "chest_press_machine")
        ),
        Exercise(
            id = "abdominal_crunch_machine",
            nameKo = "복부 크런치 머신",
            nameEn = "ABDOMINAL CRUNCH",
            category = MuscleCategory.ARM_CORE,
            equipmentType = EquipmentType.MACHINE,
            keywordsEn = listOf("ABDOMINAL", "CRUNCH", "ABS"),
            setupTipKo = "패드가 가슴 위쪽에 닿도록 앉고 발을 거치대에 걸어 고정하세요.",
            formCues = listOf(
                "1. 목이나 팔로 당기지 말고 배를 둥글게 말아 준다는 느낌으로 숙입니다.",
                "2. 내려갈 때 숨을 길게 '후~' 내쉬면 복부 자극이 배로 커집니다.",
                "3. 목이 뻐근하면 머리를 뒤로 살짝 기댄 채 배 힘만 쓰세요."
            ),
            diagramType = DiagramType.CRUNCH_MACHINE,
            defaultSets = 3,
            repMin = 12,
            repMax = 15,
            defaultRestSec = 60,
            weightBodyRatioMale = 0.30f,
            weightBodyRatioFemale = 0.20f,
            weightStepKg = 5f,
            cautionFor = setOf(PainArea.LOWER_BACK),
            alternativeIds = listOf("forearm_plank", "incline_treadmill")
        ),
        Exercise(
            id = "forearm_plank",
            nameKo = "팔꿈치 플랭크 (코어 · 초보 안전)",
            nameEn = "PLANK",
            category = MuscleCategory.ARM_CORE,
            equipmentType = EquipmentType.DUMBBELL,
            keywordsEn = listOf("PLANK", "MAT", "CORE"),
            setupTipKo = "손목 대신 팔꿈치와 아래팔을 매트에 대면 손목 통증 없이 코어를 단련할 수 있습니다.",
            formCues = listOf(
                "1. 머리부터 발끝까지 일직선이 되게 유지하고 엉덩이가 처지지 않게 합니다.",
                "2. 숨을 참지 말고 코로 마시고 입으로 천천히 내쉬면서 30~40초 버팁니다.",
                "3. 허리가 뻐근하면 무릎을 바닥에 대고 진행해도 충분합니다."
            ),
            diagramType = DiagramType.PLANK,
            defaultSets = 3,
            repMin = 30,
            repMax = 45,
            defaultRestSec = 60,
            weightBodyRatioMale = 0f,
            weightBodyRatioFemale = 0f,
            weightStepKg = 0f,
            cautionFor = emptySet(),
            alternativeIds = listOf("abdominal_crunch_machine")
        ),

        // ================= 유산소 (CARDIO) =================
        Exercise(
            id = "incline_treadmill",
            nameKo = "트레드밀 인클라인 걷기 (경사 6~10%)",
            nameEn = "TREADMILL INCLINE WALK",
            category = MuscleCategory.CARDIO,
            equipmentType = EquipmentType.CARDIO,
            keywordsEn = listOf("TREADMILL", "RUN", "WALK", "INCLINE"),
            setupTipKo = "경사도(Incline) 6~10%, 속도 4.5~5.2km/h로 맞추고 손잡이는 가볍게만 잡으세요.",
            formCues = listOf(
                "1. 뛰지 않아도 체지방 연소와 하체·엉덩이 라인 정리에 매우 효과적입니다.",
                "2. 옆 사람과 짧은 대화가 가능한 정도의 호흡(Zone 2)을 유지하세요.",
                "3. 가슴이 두근거리거나 어지러우면 즉시 속도와 경사를 낮추세요."
            ),
            diagramType = DiagramType.INCLINE_WALK,
            defaultSets = 1,
            repMin = 15,
            repMax = 25,
            defaultRestSec = 30,
            weightBodyRatioMale = 0f,
            weightBodyRatioFemale = 0f,
            weightStepKg = 0f,
            isCardio = true,
            defaultMinutes = 20,
            cautionFor = emptySet(),
            arrhythmiaSafe = true,
            alternativeIds = listOf("stationary_bike")
        ),
        Exercise(
            id = "stationary_bike",
            nameKo = "실내 사이클 (중강도 일정 페이스)",
            nameEn = "STATIONARY BIKE",
            category = MuscleCategory.CARDIO,
            equipmentType = EquipmentType.CARDIO,
            keywordsEn = listOf("CYCLE", "BIKE", "SPIN", "RECUMBENT"),
            setupTipKo = "페달이 맨 아래로 갔을 때 무릎이 살짝만 구부러지는 정도로 안장 높이를 맞추세요.",
            formCues = listOf(
                "1. 관절과 심박수 급상승 부담이 적어 안전하게 땀 빼기 좋습니다.",
                "2. 허리를 구부리지 말고 살짝 세운 채 60~75 RPM으로 꾸준히 돌리세요.",
                "3. 숨이 너무 차오르면 강도(레벨)를 1~2단계 낮춰 일정하게 유지합니다."
            ),
            diagramType = DiagramType.BIKE,
            defaultSets = 1,
            repMin = 15,
            repMax = 25,
            defaultRestSec = 30,
            weightBodyRatioMale = 0f,
            weightBodyRatioFemale = 0f,
            weightStepKg = 0f,
            isCardio = true,
            defaultMinutes = 20,
            cautionFor = emptySet(),
            arrhythmiaSafe = true,
            alternativeIds = listOf("incline_treadmill")
        )
    )

    fun byId(id: String): Exercise? = all.find { it.id == id }
}
