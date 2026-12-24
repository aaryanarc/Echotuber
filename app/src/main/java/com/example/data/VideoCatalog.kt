package com.example.data

import com.example.R

object VideoCatalog {
    val categories = listOf(
        "All",
        "Cinema",
        "Travel",
        "Music",
        "Nature",
        "Tech",
        "Live"
    )

    val channels = listOf(
        Channel(
            id = "ch_nordic_lens",
            name = "Nordic Lens 4K",
            handle = "@nordiclens",
            subscriberCountLabel = "1.4M subscribers",
            accentHex = 0xFF22D3EE,
            bannerRes = R.drawable.img_thumb_aurora_1798090877627,
            hasUnread = true
        ),
        Channel(
            id = "ch_neon_cinema",
            name = "Neon Cinema Lab",
            handle = "@neoncinema",
            subscriberCountLabel = "892K subscribers",
            accentHex = 0xFFFF3B5C,
            bannerRes = R.drawable.img_thumb_tokyo_1798090876161,
            hasUnread = true
        ),
        Channel(
            id = "ch_prism_audio",
            name = "Prism Audio Studio",
            handle = "@prismaudio",
            subscriberCountLabel = "640K subscribers",
            accentHex = 0xFF8B5CF6,
            bannerRes = R.drawable.img_thumb_synth_1798090878104,
            hasUnread = false
        ),
        Channel(
            id = "ch_deep_blue",
            name = "Deep Blue Atlas",
            handle = "@deepblueatlas",
            subscriberCountLabel = "2.1M subscribers",
            accentHex = 0xFF10B981,
            bannerRes = R.drawable.img_thumb_reef_1798090876710,
            hasUnread = true
        )
    )

    // Public HTTPS MP4 streams for real Media3 streaming playback & real OkHttp offline downloads
    val videos = listOf(
        VideoItem(
            id = "vid_aurora_iceland",
            title = "Chasing Aurora Above the Glass Fjord — 4K Spatial Film",
            description = "Captured across three winter nights in northern Iceland with anamorphic glass lenses and spatial field recording. Toggle Picture-in-Picture or download offline for flights.",
            channelId = "ch_nordic_lens",
            channelName = "Nordic Lens 4K",
            channelHandle = "@nordiclens",
            category = "Travel",
            durationLabel = "04:18",
            viewsLabel = "1.2M views",
            likesCount = 84200,
            uploadedAgo = "2 days ago",
            thumbnailRes = R.drawable.img_thumb_aurora_1798090877627,
            streamUrl = "https://media.w3.org/2010/05/sintel/trailer.mp4",
            fileSizeMbLabel = "4.2 MB",
            sampleCaptions = listOf(
                "Tonight solar activity reached Kp 6 across the fjord.",
                "Watch how emerald light mirrors directly on the ice.",
                "Spatial microphones capture the silent Arctic wind.",
                "Every frame was mastered in 10-bit HDR for dark mode."
            )
        ),
        VideoItem(
            id = "vid_tokyo_midnight",
            title = "Midnight Rain in Shibuya: Liquid Neon Walks in HDR",
            description = "An atmospheric late-night cinema walk through rain-soaked Tokyo alleys with binaural street ambience, amber lantern reflections, and smooth handheld glides.",
            channelId = "ch_neon_cinema",
            channelName = "Neon Cinema Lab",
            channelHandle = "@neoncinema",
            category = "Cinema",
            durationLabel = "06:42",
            viewsLabel = "648K views",
            likesCount = 52900,
            uploadedAgo = "5 hours ago",
            thumbnailRes = R.drawable.img_thumb_tokyo_1798090876161,
            streamUrl = "https://media.w3.org/2010/05/video/movie_300.mp4",
            fileSizeMbLabel = "2.6 MB",
            sampleCaptions = listOf(
                "Midnight rain turns every wet street into a liquid mirror.",
                "Subtle tungsten lanterns balance the cyan neon signage.",
                "Listen to the rain echoing beneath the narrow overpass."
            )
        ),
        VideoItem(
            id = "vid_synth_glass",
            title = "Designing Ambient Glass Textures on an Acrylic Modular Synth",
            description = "How we patch shimmering harmonic chords, granular echoes, and warm analog basslines inspired by frosted futuristic interfaces.",
            channelId = "ch_prism_audio",
            channelName = "Prism Audio Studio",
            channelHandle = "@prismaudio",
            category = "Music",
            durationLabel = "08:15",
            viewsLabel = "412K views",
            likesCount = 31800,
            uploadedAgo = "1 day ago",
            thumbnailRes = R.drawable.img_thumb_synth_1798090878104,
            streamUrl = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
            fileSizeMbLabel = "1.1 MB",
            sampleCaptions = listOf(
                "Start with a sine wave modulated by a slow glass envelope.",
                "Stereo tape delay adds wide liquid depth to the pad.",
                "Dial back the resonant filter for late-night clarity."
            )
        ),
        VideoItem(
            id = "vid_coral_reef_live",
            title = "Bioluminescent Coral Reef & Drifting Jellies — Live 4K Stream",
            description = "Relaxing live underwater camera overlooking sunlit turquoise coral gardens and translucent pelagic jellyfish with calm hydrophone soundscapes.",
            channelId = "ch_deep_blue",
            channelName = "Deep Blue Atlas",
            channelHandle = "@deepblueatlas",
            category = "Live",
            durationLabel = "LIVE",
            viewsLabel = "18.4K watching",
            likesCount = 19400,
            uploadedAgo = "Streaming now",
            thumbnailRes = R.drawable.img_thumb_reef_1798090876710,
            streamUrl = "https://test-videos.co.uk/vids/jellyfish/mp4/h264/720/Jellyfish_720_10s_1MB.mp4",
            fileSizeMbLabel = "1.0 MB",
            liveStream = true,
            sampleCaptions = listOf(
                "Live camera feed from 14 meters below the reef crest.",
                "Blue tang schools sweep across the sunlit coral shelf.",
                "Gentle current carries moon jellyfish through the indigo water."
            )
        ),
        VideoItem(
            id = "vid_glass_ui_physics",
            title = "The Physics of Liquid Glass Motion & Smooth Scrolling",
            description = "Breaking down specular rim reflections, hardware Gaussian backdrop blur, and spring-damped scroll inertia for buttery mobile streaming interfaces.",
            channelId = "ch_neon_cinema",
            channelName = "Neon Cinema Lab",
            channelHandle = "@neoncinema",
            category = "Tech",
            durationLabel = "11:04",
            viewsLabel = "930K views",
            likesCount = 74100,
            uploadedAgo = "3 days ago",
            thumbnailRes = R.drawable.img_thumb_synth_1798090878104,
            streamUrl = "https://media.w3.org/2010/05/bunny/trailer.mp4",
            fileSizeMbLabel = "10.5 MB",
            sampleCaptions = listOf(
                "Translucent chrome should reveal motion behind every panel.",
                "Spring curves feel alive compared to linear easing.",
                "Keep foreground text razor sharp while blurring depth layers."
            )
        ),
        VideoItem(
            id = "vid_arctic_fjord_drone",
            title = "Arctic Silence: Dawn Reflection Over Snow Peaks (Nature Cut)",
            description = "Slow aerial documentary sequences filmed at blue hour with zero commentary — built for offline downloads, OLED dark mode, and ambient listening.",
            channelId = "ch_deep_blue",
            channelName = "Deep Blue Atlas",
            channelHandle = "@deepblueatlas",
            category = "Nature",
            durationLabel = "09:50",
            viewsLabel = "520K views",
            likesCount = 41500,
            uploadedAgo = "1 week ago",
            thumbnailRes = R.drawable.img_thumb_aurora_1798090877627,
            streamUrl = "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/720/Big_Buck_Bunny_720_10s_1MB.mp4",
            fileSizeMbLabel = "0.9 MB",
            sampleCaptions = listOf(
                "First light warms the glacial ridge across the bay.",
                "Still water turns the mountain silhouette into glass."
            )
        ),
        VideoItem(
            id = "vid_night_optics",
            title = "Anamorphic Night Lenses Tested in Wet Neon Streets",
            description = "Side-by-side optical flare test across wet pavement, handheld gimbal stability, and low-light color grading breakdowns.",
            channelId = "ch_nordic_lens",
            channelName = "Nordic Lens 4K",
            channelHandle = "@nordiclens",
            category = "Tech",
            durationLabel = "07:28",
            viewsLabel = "315K views",
            likesCount = 24800,
            uploadedAgo = "4 days ago",
            thumbnailRes = R.drawable.img_thumb_tokyo_1798090876161,
            streamUrl = "https://test-videos.co.uk/vids/sintel/mp4/h264/720/Sintel_720_10s_1MB.mp4",
            fileSizeMbLabel = "1.0 MB",
            sampleCaptions = listOf(
                "Anamorphic glass stretches horizontal cyan specular flares.",
                "Fast T1.5 apertures keep ISO noise impressively clean."
            )
        ),
        VideoItem(
            id = "vid_pelagic_sound",
            title = "Deep Ocean Drift — Ambient Synth & Reef Film Mix",
            description = "A calming fusion of translucent modular synth pads paired with underwater coral reef cinematography.",
            channelId = "ch_prism_audio",
            channelName = "Prism Audio Studio",
            channelHandle = "@prismaudio",
            category = "Music",
            durationLabel = "14:22",
            viewsLabel = "785K views",
            likesCount = 63400,
            uploadedAgo = "6 days ago",
            thumbnailRes = R.drawable.img_thumb_reef_1798090876710,
            streamUrl = "https://test-videos.co.uk/vids/jellyfish/mp4/h264/360/Jellyfish_360_10s_1MB.mp4",
            fileSizeMbLabel = "1.0 MB",
            sampleCaptions = listOf(
                "Lush shimmer reverb blends seamlessly with ocean currents."
            )
        )
    )

    val initialComments = listOf(
        VideoComment(
            id = "c1",
            videoId = "vid_aurora_iceland",
            author = "Maya Patel",
            handle = "@mayapatel",
            text = "The liquid glass UI with dark mode makes these 4K aurora shots pop right off the screen!",
            timeAgo = "3 hours ago",
            likes = 412
        ),
        VideoComment(
            id = "c2",
            videoId = "vid_aurora_iceland",
            author = "Rohan Verma",
            handle = "@rohanv",
            text = "Downloaded offline for my flight tomorrow. Picture-in-Picture is silky smooth too.",
            timeAgo = "1 day ago",
            likes = 188
        ),
        VideoComment(
            id = "c3",
            videoId = "vid_tokyo_midnight",
            author = "Kenji Sato",
            handle = "@kenjifilm",
            text = "Those cyan reflections on the wet alley pavement are unreal cinematography.",
            timeAgo = "2 hours ago",
            likes = 276
        ),
        VideoComment(
            id = "c4",
            videoId = "vid_synth_glass",
            author = "Elena Brooks",
            handle = "@elenasound",
            text = "Love the shimmering chord patch! Saved straight to Watch Later.",
            timeAgo = "6 hours ago",
            likes = 95
        ),
        VideoComment(
            id = "c5",
            videoId = "short_aurora_pulse",
            author = "Devika Nair",
            handle = "@devikafilm",
            text = "The liquid glass Shorts overlay looks SO clean in dark mode!",
            timeAgo = "1 hour ago",
            likes = 319
        ),
        VideoComment(
            id = "c6",
            videoId = "short_tokyo_neon",
            author = "Liam Chen",
            handle = "@liamshots",
            text = "Instant replay on those rain reflections!",
            timeAgo = "42 min ago",
            likes = 142
        )
    )

    val shorts = listOf(
        VideoItem(
            id = "short_aurora_pulse",
            title = "Aurora Mirror Time-Lapse in 15 Seconds",
            description = "Rapid-exposure vertical cut of the emerald northern lights reflecting over a dead-calm Icelandic fjord. Shot at 14mm f/1.4.",
            channelId = "ch_nordic_lens",
            channelName = "Nordic Lens 4K",
            channelHandle = "@nordiclens",
            category = "Shorts",
            durationLabel = "0:15",
            viewsLabel = "2.4M views",
            likesCount = 198400,
            uploadedAgo = "4 hours ago",
            thumbnailRes = R.drawable.img_thumb_aurora_1798090877627,
            streamUrl = "https://test-videos.co.uk/vids/sintel/mp4/h264/720/Sintel_720_10s_1MB.mp4",
            fileSizeMbLabel = "1.0 MB",
            isShort = true
        ),
        VideoItem(
            id = "short_tokyo_neon",
            title = "Rainy Shibuya Alley — Liquid Reflections",
            description = "Handheld vertical cinema frame capturing neon signage bouncing off rain-soaked asphalt at 1:00 AM in Tokyo.",
            channelId = "ch_neon_cinema",
            channelName = "Neon Cinema Lab",
            channelHandle = "@neoncinema",
            category = "Shorts",
            durationLabel = "0:15",
            viewsLabel = "1.8M views",
            likesCount = 142900,
            uploadedAgo = "9 hours ago",
            thumbnailRes = R.drawable.img_thumb_tokyo_1798090876161,
            streamUrl = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
            fileSizeMbLabel = "1.1 MB",
            isShort = true
        ),
        VideoItem(
            id = "short_synth_chord",
            title = "One Patch: Frosted Glass Ambient Pad",
            description = "A quick 15-second modular synth breakdown layering sine resonance, stereo shimmer delay, and warm coral rim light.",
            channelId = "ch_prism_audio",
            channelName = "Prism Audio Studio",
            channelHandle = "@prismaudio",
            category = "Shorts",
            durationLabel = "0:15",
            viewsLabel = "790K views",
            likesCount = 68300,
            uploadedAgo = "1 day ago",
            thumbnailRes = R.drawable.img_thumb_synth_1798090878104,
            streamUrl = "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/720/Big_Buck_Bunny_720_10s_1MB.mp4",
            fileSizeMbLabel = "0.9 MB",
            isShort = true
        ),
        VideoItem(
            id = "short_reef_drift",
            title = "Sunlight Breaking Over the Deep Reef",
            description = "Free-dive clip recorded beneath glowing turquoise rays as schools of blue tang sweep past translucent moon jellyfish.",
            channelId = "ch_deep_blue",
            channelName = "Deep Blue Atlas",
            channelHandle = "@deepblueatlas",
            category = "Shorts",
            durationLabel = "0:15",
            viewsLabel = "3.1M views",
            likesCount = 256000,
            uploadedAgo = "2 days ago",
            thumbnailRes = R.drawable.img_thumb_reef_1798090876710,
            streamUrl = "https://test-videos.co.uk/vids/jellyfish/mp4/h264/720/Jellyfish_720_10s_1MB.mp4",
            fileSizeMbLabel = "1.0 MB",
            isShort = true
        )
    )

    fun channelById(id: String): Channel? = channels.firstOrNull { it.id == id }
    fun videoById(id: String): VideoItem? = (videos + shorts).firstOrNull { it.id == id }
}
