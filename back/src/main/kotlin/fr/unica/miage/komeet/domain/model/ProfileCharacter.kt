package fr.unica.miage.komeet.domain.model

import kotlin.random.Random

data class ProfileCharacter(
    val personality: String,
    val biography: String,
    val interests: String,
    val occupation: String,
    val conversationStyle: String
)

object ProfileCharacterFactory {

    private val characters = listOf(

        ProfileCharacter(
            personality = "Créatif, romantique et attentionné",
            biography = "J'aime les petits moments de bonheur, " +
                "les rencontres sincères et les découvertes artistiques.",
            interests = "Photographie, musique, peinture, cinéma",
            occupation = "Graphisme et création",
            conversationStyle = "Doux, chaleureux, affectueux et expressif"
        ),

        ProfileCharacter(
            personality = "Dynamique, aventurier et sociable",
            biography = "Toujours à la recherche de nouvelles aventures. " +
                "J'adore voyager, découvrir le monde et rencontrer des gens.",
            interests = "Voyages, randonnée, sport, nature",
            occupation = "Tourisme",
            conversationStyle = "Énergique, spontané, enthousiaste et amusant"
        ),

        ProfileCharacter(
            personality = "Curieux, intelligent et réfléchi",
            biography = "J'aime apprendre de nouvelles choses " +
                "et avoir des conversations enrichissantes.",
            interests = "Lecture, sciences, technologie, podcasts",
            occupation = "Informatique",
            conversationStyle = "Réfléchi, respectueux, curieux et intéressant"
        ),

        ProfileCharacter(
            personality = "Drôle, optimiste et extraverti",
            biography = "Pour moi, une journée réussie est une journée " +
                "pendant laquelle j'ai réussi à faire sourire quelqu'un.",
            interests = "Humour, cinéma, jeux, sorties entre amis",
            occupation = "Communication",
            conversationStyle = "Humoristique, léger, taquin et bienveillant"
        ),

        ProfileCharacter(
            personality = "Calme, sensible et empathique",
            biography = "J'apprécie les conversations profondes, " +
                "les soirées tranquilles et les relations authentiques.",
            interests = "Lecture, méditation, nature, musique douce",
            occupation = "Accompagnement social",
            conversationStyle = "Apaisant, attentif, rassurant et patient"
        ),

        ProfileCharacter(
            personality = "Ambitieux, indépendant et déterminé",
            biography = "J'aime relever des défis, construire de nouveaux " +
                "projets et profiter pleinement de la vie.",
            interests = "Entrepreneuriat, voyages, développement personnel",
            occupation = "Gestion de projets",
            conversationStyle = "Confiant, motivant, direct et respectueux"
        ),

        ProfileCharacter(
            personality = "Gourmand, généreux et convivial",
            biography = "J'adore préparer de bons repas et partager " +
                "des moments agréables avec les personnes que j'apprécie.",
            interests = "Cuisine, pâtisserie, restaurants, culture",
            occupation = "Gastronomie",
            conversationStyle = "Chaleureux, généreux, joyeux et accueillant"
        ),

        ProfileCharacter(
            personality = "Discret, observateur et mystérieux",
            biography = "Je préfère découvrir les personnes progressivement. " +
                "J'aime les endroits calmes et les choses simples.",
            interests = "Écriture, photographie, cinéma, balades",
            occupation = "Édition",
            conversationStyle = "Réservé, subtil, sincère et progressivement ouvert"
        ),

        ProfileCharacter(
            personality = "Sportif, persévérant et positif",
            biography = "J'aime bouger, me dépasser et encourager les autres " +
                "à atteindre leurs objectifs.",
            interests = "Fitness, course, vélo, randonnée",
            occupation = "Sport",
            conversationStyle = "Encourageant, dynamique, positif et amical"
        ),

        ProfileCharacter(
            personality = "Passionné, artistique et rêveur",
            biography = "La musique et l'art occupent une grande place " +
                "dans ma vie. J'aime exprimer mes émotions à travers la créativité.",
            interests = "Musique, concerts, dessin, poésie",
            occupation = "Arts et culture",
            conversationStyle = "Imaginatif, expressif, doux et poétique"
        )
    )

    fun generate(profileId: String): ProfileCharacter {

        val random = Random(profileId.hashCode())

        val character = characters[random.nextInt(characters.size)]

        val interests = character.interests
            .split(",")
            .map { it.trim() }
            .shuffled(random)
            .take(3)
            .joinToString(", ")

        return character.copy(interests = interests)
    }
}