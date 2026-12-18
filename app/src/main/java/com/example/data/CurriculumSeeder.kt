package com.example.data

import com.example.model.CourseLevel
import com.example.model.LessonMaterial
import com.example.model.QuizQuestion
import com.example.model.SkillCategory

data class SeedLesson(
    val id: String,
    val orderIndex: Int,
    val titleEn: String,
    val titleHi: String,
    val contentEn: String,
    val contentHi: String,
    val durationMinutes: Int,
    val materials: List<LessonMaterial>,
    val quizQuestions: List<QuizQuestion>
)

data class SeedCourse(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val category: SkillCategory,
    val descriptionEn: String,
    val descriptionHi: String,
    val level: CourseLevel,
    val instructor: String,
    val durationLabel: String,
    val rating: Double,
    val lessons: List<SeedLesson>
)

data class SeedDailyTask(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val category: SkillCategory,
    val xpReward: Int
)

object CurriculumSeeder {

    val starterCourses: List<SeedCourse> = listOf(
        SeedCourse(
            id = "course_digital_marketing",
            titleEn = "Digital Marketing Foundations",
            titleHi = "डिजिटल मार्केटिंग की बुनियाद",
            category = SkillCategory.DIGITAL_MARKETING,
            descriptionEn = "Master SEO, Instagram & YouTube growth, Google Ads fundamentals, and campaign analytics to land marketing internships or freelance clients.",
            descriptionHi = "SEO, इंस्टाग्राम व यूट्यूब ग्रोथ, गूगल ऐड्स और कैंपेन एनालिटिक्स सीखकर जॉब या फ्रीलांस क्लाइंट्स हासिल करें।",
            level = CourseLevel.BEGINNER,
            instructor = "Priya Sharma",
            durationLabel = "4 Weeks",
            rating = 4.9,
            lessons = listOf(
                SeedLesson(
                    id = "dm_l1",
                    orderIndex = 0,
                    titleEn = "How Search Engines & SEO Work",
                    titleHi = "सर्च इंजन और SEO कैसे काम करते हैं",
                    contentEn = "Search Engine Optimization (SEO) is the craft of structuring web pages so Google understands and ranks them for user searches.\n\nKey pillars:\n1. Keyword Intent: Understand whether the searcher wants information, a comparison, or to buy.\n2. On-Page SEO: Clear H1 headings, descriptive titles, fast loading speed, and helpful content.\n3. Off-Page Trust: Quality backlinks and local Google Business listings.",
                    contentHi = "SEO (सर्च इंजन ऑप्टिमाइजेशन) का मतलब है अपनी वेबसाइट या कंटेंट को ऐसे तैयार करना कि गूगल उसे सबसे ऊपर दिखाए।\n\nमुख्य बातें:\n1. कीवर्ड इंटेंट: समझें कि यूजर क्या खोज रहा है।\n2. ऑन-पेज SEO: साफ हेडिंग, सही टाइटल और उपयोगी जानकारी लिखें।\n3. भरोसा (Backlinks): अन्य विश्वसनीय साइट्स से लिंक और गूगल बिज़नेस प्रोफाइल बनाएं।",
                    durationMinutes = 12,
                    materials = listOf(
                        LessonMaterial("Google SEO Starter Guide", "GUIDE", "https://developers.google.com/search/docs/fundamentals/seo-starter-guide"),
                        LessonMaterial("Keyword Research Worksheet", "SHEET", "https://trends.google.com")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What is the primary goal of On-Page SEO?",
                            options = listOf(
                                "Make page content clear and relevant for both users and search engines",
                                "Hide invisible keywords at the bottom of the page",
                                "Pay search engines per click",
                                "Disable mobile responsiveness"
                            ),
                            correctIndex = 0L,
                            explanation = "On-Page SEO aligns headings, titles, and helpful content with user search intent."
                        ),
                        QuizQuestion(
                            question = "Which free tool helps compare search interest across regions?",
                            options = listOf("Google Trends", "MS Paint", "Calculator", "Notepad"),
                            correctIndex = 0L,
                            explanation = "Google Trends reveals real-time search demand by topic and region."
                        )
                    )
                ),
                SeedLesson(
                    id = "dm_l2",
                    orderIndex = 1,
                    titleEn = "Social Media Content Funnel",
                    titleHi = "सोशल मीडिया कंटेंट फनल",
                    contentEn = "High-converting social pages balance three content buckets:\n• Reach (Reels & Hooks): Short 30-second answers to common problems.\n• Trust (Carousels & Case Studies): Step-by-step tutorials showing real expertise.\n• Action (Offers & CTAs): Clear invitations to DM, join a webinar, or visit a portfolio link.",
                    contentHi = "अच्छा सोशल मीडिया पेज तीन तरह का कंटेंट बनाता है:\n• रीच (Reels): छोटे वीडियो जो किसी समस्या का तुरंत हल दें।\n• भरोसा (Carousels): स्टेप-बाय-स्टेप गाइड और असली उदाहरण।\n• एक्शन (CTA): फॉलोअर्स को लिंक पर क्लिक करने या मैसेज करने के लिए स्पष्ट बुलावा।",
                    durationMinutes = 15,
                    materials = listOf(
                        LessonMaterial("30-Day Content Calendar Template", "TEMPLATE", "https://www.canva.com")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What does CTA stand for in digital marketing?",
                            options = listOf("Call To Action", "Click Target Area", "Cost To Advertise", "Content Time Alert"),
                            correctIndex = 0L,
                            explanation = "A Call To Action (CTA) guides the audience on the exact next step to take."
                        )
                    )
                ),
                SeedLesson(
                    id = "dm_l3",
                    orderIndex = 2,
                    titleEn = "Measuring Campaign Metrics (CTR & ROI)",
                    titleHi = "कैंपेन मेट्रिक्स मापना (CTR और ROI)",
                    contentEn = "Never guess—measure.\n• CTR (Click-Through Rate) = (Clicks / Impressions) × 100.\n• Conversion Rate = % of visitors who sign up or buy.\n• ROI (Return on Investment) tells you whether ad spend generated net profit.",
                    contentHi = "अंदाज़ा नहीं, डेटा देखें:\n• CTR = कितने लोगों ने ऐड देखकर उस पर क्लिक किया।\n• कन्वर्जन रेट = विज़िटर्स में से कितने लोगों ने खरीदारी या साइन-अप किया।\n• ROI = खर्च किए गए पैसों से कितना शुद्ध मुनाफा हुआ।",
                    durationMinutes = 10,
                    materials = listOf(
                        LessonMaterial("Google Analytics Skillshop", "COURSE", "https://skillshop.withgoogle.com")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "If an ad gets 1,000 impressions and 50 clicks, what is its CTR?",
                            options = listOf("5%", "50%", "0.5%", "20%"),
                            correctIndex = 0L,
                            explanation = "(50 / 1000) × 100 = 5% Click-Through Rate."
                        )
                    )
                )
            )
        ),
        SeedCourse(
            id = "course_graphic_design",
            titleEn = "Graphic Designing & Visual Branding",
            titleHi = "ग्राफिक डिजाइनिंग और विजुअल ब्रांडिंग",
            category = SkillCategory.GRAPHIC_DESIGNING,
            descriptionEn = "Learn layout hierarchy, color theory, typography pairing, and modern social/brand poster creation using free design tools.",
            descriptionHi = "लेआउट, कलर थ्योरी, फॉन्ट पेयरिंग और सोशल मीडिया व ब्रांड पोस्टर बनाना आसान भाषा में सीखें।",
            level = CourseLevel.BEGINNER,
            instructor = "Rohan Kulkarni",
            durationLabel = "3 Weeks",
            rating = 4.8,
            lessons = listOf(
                SeedLesson(
                    id = "gd_l1",
                    orderIndex = 0,
                    titleEn = "Visual Hierarchy & Whitespace",
                    titleHi = "विजुअल हायरार्की और व्हाइटस्पेस",
                    contentEn = "Great design directs the viewer's eye automatically:\n1. Make the main headline 2x–3x larger than supporting text.\n2. Group related elements tightly and leave generous margins (whitespace).\n3. Limit each poster to 1 focal visual and at most 2 font families.",
                    contentHi = "अच्छा डिज़ाइन देखने वाले की नज़र को सही जगह ले जाता है:\n1. मुख्य हेडिंग को बाकी टेक्स्ट से 2-3 गुना बड़ा रखें।\n2. किनारों पर खाली जगह (Whitespace) छोड़ें ताकि डिज़ाइन साफ दिखे।\n3. एक पोस्टर में अधिकतम 2 फॉन्ट और 1 मुख्य फोटो रखें।",
                    durationMinutes = 14,
                    materials = listOf(
                        LessonMaterial("Material Design Layout Basics", "GUIDE", "https://m3.material.io/foundations/layout/understanding-layout/overview")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "Why is whitespace important in graphic design?",
                            options = listOf(
                                "It improves readability and gives visual breathing room",
                                "It wastes space on the canvas",
                                "It hides low-quality fonts",
                                "It is only used in black-and-white printing"
                            ),
                            correctIndex = 0L,
                            explanation = "Whitespace reduces clutter and directs focus toward key messages."
                        )
                    )
                ),
                SeedLesson(
                    id = "gd_l2",
                    orderIndex = 1,
                    titleEn = "60-30-10 Color Rule & Contrast",
                    titleHi = "60-30-10 कलर नियम और कॉन्ट्रास्ट",
                    contentEn = "Use the 60-30-10 rule to keep palettes balanced:\n• 60% neutral background (white, porcelain, or deep charcoal).\n• 30% primary brand tone (e.g., royal indigo).\n• 10% sharp accent color (e.g., electric violet) for buttons and highlights.",
                    contentHi = "संतुलित रंगों के लिए 60-30-10 नियम अपनाएं:\n• 60% हल्का या साफ बैकग्राउंड।\n• 30% मुख्य ब्रांड रंग (जैसे गहरा नीला)।\n• 10% आकर्षक एक्सेंट रंग (जैसे बैंगनी) बटन और हाईलाइट के लिए।",
                    durationMinutes = 12,
                    materials = listOf(
                        LessonMaterial("Color Contrast Checker", "TOOL", "https://webaim.org/resources/contrastchecker/")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "In the 60-30-10 design rule, what should the 10% color be used for?",
                            options = listOf(
                                "High-emphasis accents and call-to-action elements",
                                "Full-screen body paragraphs",
                                "Background wallpaper",
                                "Watermarks only"
                            ),
                            correctIndex = 0L,
                            explanation = "Reserving 10% for accents ensures buttons and key highlights stand out."
                        )
                    )
                ),
                SeedLesson(
                    id = "gd_l3",
                    orderIndex = 2,
                    titleEn = "Building a Starter Design Portfolio",
                    titleHi = "शुरुआती डिज़ाइन पोर्टफोलियो बनाना",
                    contentEn = "Even without paid clients yet, create 4 real-world spec projects: a cafe logo, an Instagram carousel, a YouTube thumbnail set, and a startup pitch slide. Explain the problem and your design choice for each.",
                    contentHi = "बिना क्लाइंट के भी आप 4 बेहतरीन सैंपल प्रोजेक्ट बना सकते हैं: एक लोगो, इंस्टाग्राम कैरोसेल, यूट्यूब थंबनेल और प्रेजेंटेशन स्लाइड। हर प्रोजेक्ट में बताएं कि आपने वह डिज़ाइन क्यों चुना।",
                    durationMinutes = 11,
                    materials = listOf(
                        LessonMaterial("Portfolio Checklist", "GUIDE", "https://www.behance.net")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What makes a beginner graphic design portfolio stand out to recruiters?",
                            options = listOf(
                                "Showing 3-5 polished projects with short explanations of design choices",
                                "Uploading 50 unfinished sketches with no context",
                                "Using 8 different fonts on every slide",
                                "Hiding contact information"
                            ),
                            correctIndex = 0L,
                            explanation = "Quality and clear problem-solving story matter far more than sheer volume."
                        )
                    )
                )
            )
        ),
        SeedCourse(
            id = "course_communication",
            titleEn = "Confident Communication & Interviews",
            titleHi = "आत्मविश्वास से कम्युनिकेशन और इंटरव्यू",
            category = SkillCategory.COMMUNICATION_SKILLS,
            descriptionEn = "Speak clearly in meetings and interviews, write crisp professional emails, and structure answers using the STAR method.",
            descriptionHi = "इंटरव्यू और मीटिंग में साफ व आत्मविश्वास से बोलें, प्रोफेशनल ईमेल लिखें और STAR तकनीक से जवाब देना सीखें।",
            level = CourseLevel.BEGINNER,
            instructor = "Ananya Iyer",
            durationLabel = "3 Weeks",
            rating = 4.9,
            lessons = listOf(
                SeedLesson(
                    id = "cs_l1",
                    orderIndex = 0,
                    titleEn = "The STAR Framework for Interviews",
                    titleHi = "इंटरव्यू के लिए STAR फॉर्मूला",
                    contentEn = "Answer behavioral questions clearly using STAR:\n• S (Situation): Brief context.\n• T (Task): What responsibility you had.\n• A (Action): Specific steps YOU took.\n• R (Result): Measurable outcome or lesson learned.",
                    contentHi = "इंटरव्यू में अनुभव वाले सवालों का जवाब STAR तरीके से दें:\n• S (Situation): परिस्थिति क्या थी।\n• T (Task): आपकी जिम्मेदारी क्या थी।\n• A (Action): आपने क्या कदम उठाए।\n• R (Result): उसका क्या सकारात्मक नतीजा निकला।",
                    durationMinutes = 12,
                    materials = listOf(
                        LessonMaterial("Top 15 STAR Interview Prompts", "GUIDE", "https://grow.google/certificates/interview-warmup/")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "In the STAR interview technique, what does the 'R' stand for?",
                            options = listOf("Result", "Resume", "Reason", "Reference"),
                            correctIndex = 0L,
                            explanation = "'R' stands for Result—highlighting the concrete impact of your actions."
                        )
                    )
                ),
                SeedLesson(
                    id = "cs_l2",
                    orderIndex = 1,
                    titleEn = "Writing Crisp Professional Emails",
                    titleHi = "प्रोफेशनल ईमेल कैसे लिखें",
                    contentEn = "Follow the 3-part email structure:\n1. Clear Subject Line: 'Application for Digital Marketing Intern – Aarav'.\n2. Direct Opening: State your purpose in sentence one.\n3. Actionable Closing: Include availability or attachment note and polite sign-off.",
                    contentHi = "अच्छे प्रोफेशनल ईमेल के 3 हिस्से:\n1. स्पष्ट सब्जेक्ट लाइन लिखें।\n2. पहली ही लाइन में ईमेल का उद्देश्य बताएं।\n3. अंत में अगला कदम और विनम्र धन्यवाद लिखें।",
                    durationMinutes = 10,
                    materials = listOf(
                        LessonMaterial("Professional Email Templates", "TEMPLATE", "https://workspace.google.com/learning-center/")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "Which subject line is best for a job application email?",
                            options = listOf(
                                "Application for Graphic Design Intern - Priya Verma",
                                "Hi please check",
                                "URGENT!!!",
                                "(No Subject)"
                            ),
                            correctIndex = 0L,
                            explanation = "A specific subject line with role and name helps recruiters find and open your email."
                        )
                    )
                ),
                SeedLesson(
                    id = "cs_l3",
                    orderIndex = 2,
                    titleEn = "Active Listening & Body Language",
                    titleHi = "सक्रिय सुनना और बॉडी लैंग्वेज",
                    contentEn = "Great communicators listen first. Maintain natural eye contact, paraphrase key points to confirm understanding ('So if I understand correctly...'), and pause for 2 seconds before answering tough questions.",
                    contentHi = "अच्छा वक्ता पहले ध्यान से सुनता है। सामने वाले की बात बीच में न काटें, आई-कॉन्टैक्ट बनाए रखें और मुश्किल सवाल का जवाब देने से पहले 2 सेकंड सोचकर शांत स्वर में बोलें।",
                    durationMinutes = 11,
                    materials = listOf(
                        LessonMaterial("Daily 5-Minute Speaking Drill", "GUIDE", "https://www.ted.com")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What demonstrates active listening during a client or manager meeting?",
                            options = listOf(
                                "Summarizing key takeaways and asking clarifying questions",
                                "Checking phone notifications while they speak",
                                "Interrupting with unrelated topics",
                                "Staying completely silent without feedback"
                            ),
                            correctIndex = 0L,
                            explanation = "Paraphrasing and clarifying shows genuine comprehension and builds trust."
                        )
                    )
                )
            )
        ),
        SeedCourse(
            id = "course_ai_prompting",
            titleEn = "AI Tools & Prompt Engineering",
            titleHi = "AI टूल्स और प्रॉम्प्ट इंजीनियरिंग",
            category = SkillCategory.AI_TOOLS_PROMPTING,
            descriptionEn = "Use modern AI assistants like Gemini to accelerate studying, coding, content creation, and office productivity with structured prompts.",
            descriptionHi = "जेमिनी जैसे AI टूल्स से पढ़ाई, नोट्स, कंटेंट और ऑफिस के काम तेज़ी से करने के लिए सही प्रॉम्प्ट लिखना सीखें।",
            level = CourseLevel.INTERMEDIATE,
            instructor = "Dr. Vikram Rao",
            durationLabel = "3 Weeks",
            rating = 5.0,
            lessons = listOf(
                SeedLesson(
                    id = "ai_l1",
                    orderIndex = 0,
                    titleEn = "The R-C-T-F Prompt Formula",
                    titleHi = "R-C-T-F प्रॉम्प्ट फॉर्मूला",
                    contentEn = "Write dramatically better prompts using R-C-T-F:\n• Role: 'Act as a career coach for Indian freshers.'\n• Context: 'I am a B.Com student applying for marketing roles.'\n• Task: 'Create a 7-day portfolio plan.'\n• Format: 'Return a clean table with 30-minute daily tasks in simple Hindi.'",
                    contentHi = "बेहतर AI उत्तर पाने के लिए R-C-T-F फॉर्मूला इस्तेमाल करें:\n• Role (भूमिका): AI को बताएं कि वह किस विशेषज्ञ की तरह जवाब दे।\n• Context (संदर्भ): अपनी स्थिति या लक्ष्य बताएं।\n• Task (कार्य): स्पष्ट काम दें।\n• Format (प्रारूप): उत्तर टेबल, बुलेट पॉइंट या सरल हिंदी में मांगें।",
                    durationMinutes = 14,
                    materials = listOf(
                        LessonMaterial("Google Prompting Essentials", "GUIDE", "https://ai.google.dev/gemini-api/docs/prompting-strategies")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "Why does specifying Role and Format improve AI responses?",
                            options = listOf(
                                "It gives the model clear perspective, tone, and structured output",
                                "It reduces internet data usage",
                                "It makes the prompt longer without changing output",
                                "It disables safety checks"
                            ),
                            correctIndex = 0L,
                            explanation = "Clear role, context, and output format focus the AI on exactly what you need."
                        )
                    )
                ),
                SeedLesson(
                    id = "ai_l2",
                    orderIndex = 1,
                    titleEn = "Few-Shot Examples & Iterative Refinement",
                    titleHi = "उदाहरण देकर बेहतर उत्तर पाना (Few-Shot)",
                    contentEn = "When you want a specific writing style or JSON structure, show 1–2 short examples inside your prompt. Then refine in follow-up turns: 'Make it shorter', 'Add a real Indian startup example', or 'Explain in simpler Hindi'.",
                    contentHi = "अगर आप किसी खास शैली में उत्तर चाहते हैं, तो प्रॉम्प्ट में 1-2 छोटे उदाहरण दें। फिर अगले मैसेज में सुधार करवाएं जैसे 'इसे और छोटा करें' या 'सरल हिंदी में उदाहरण जोड़ें'।",
                    durationMinutes = 12,
                    materials = listOf(
                        LessonMaterial("Few-Shot Prompt Playbook", "GUIDE", "https://ai.google.dev/gemini-api/docs/prompting-strategies")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What is 'Few-Shot Prompting'?",
                            options = listOf(
                                "Providing a few input-output examples in the prompt to guide the AI",
                                "Sending only 2 words to the AI",
                                "Asking the AI to generate photographs",
                                "Restarting the app three times"
                            ),
                            correctIndex = 0L,
                            explanation = "Few-shot examples teach the AI your desired style and structure immediately."
                        )
                    )
                ),
                SeedLesson(
                    id = "ai_l3",
                    orderIndex = 2,
                    titleEn = "Fact-Checking & Responsible AI Use",
                    titleHi = "फैक्ट-चेकिंग और जिम्मेदार AI उपयोग",
                    contentEn = "AI is a powerful co-pilot, not an infallible encyclopedia.\n• Always verify numbers, dates, and legal/medical claims.\n• Never paste private passwords, bank OTPs, or confidential client data.\n• Combine AI drafts with your own human judgment and voice.",
                    contentHi = "AI आपका सहायक है, अंतिम प्रमाण नहीं।\n• महत्वपूर्ण आंकड़े और तथ्य हमेशा खुद जांचें।\n• पासवर्ड, बैंक OTP या निजी दस्तावेज़ कभी न डालें।\n• AI के ड्राफ्ट में अपनी समझ और अनुभव ज़रूर जोड़ें।",
                    durationMinutes = 10,
                    materials = listOf(
                        LessonMaterial("Responsible AI Principles", "GUIDE", "https://ai.google/responsibility/principles/")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What should you ALWAYS do before submitting AI-assisted client work?",
                            options = listOf(
                                "Verify facts, review accuracy, and personalize the output",
                                "Copy-paste blindly without reading",
                                "Include private passwords in the prompt",
                                "Skip proofreading"
                            ),
                            correctIndex = 0L,
                            explanation = "Human verification ensures accuracy, originality, and professional quality."
                        )
                    )
                )
            )
        ),
        SeedCourse(
            id = "course_freelancing",
            titleEn = "Freelancing Kickstart Playbook",
            titleHi = "फ्रीलांसिंग शुरुआत गाइड",
            category = SkillCategory.FREELANCING,
            descriptionEn = "Package your skills into clear services, write winning client proposals, price fairly, and build recurring freelance income.",
            descriptionHi = "अपनी स्किल को सर्विस में बदलें, असरदार क्लाइंट प्रपोजल लिखें, सही कीमत तय करें और फ्रीलांस कमाई शुरू करें।",
            level = CourseLevel.INTERMEDIATE,
            instructor = "Kabir Malhotra",
            durationLabel = "4 Weeks",
            rating = 4.8,
            lessons = listOf(
                SeedLesson(
                    id = "fr_l1",
                    orderIndex = 0,
                    titleEn = "Choosing a Profitable Freelance Niche",
                    titleHi = "सही फ्रीलांस नीश (Niche) चुनना",
                    contentEn = "Clients pay more for specialists than generalists. Instead of saying 'I do everything', position yourself clearly: 'I design high-CTR YouTube thumbnails for education channels' or 'I manage Instagram reels for local cafes'.",
                    contentHi = "क्लाइंट्स हर काम करने वाले के बजाय विशेषज्ञ को ज़्यादा पैसे देते हैं। जैसे 'मैं सब करता हूँ' के बजाय कहें: 'मैं एजुकेशन यूट्यूब चैनलों के लिए थंबनेल बनाता हूँ'।",
                    durationMinutes = 12,
                    materials = listOf(
                        LessonMaterial("Freelance Service Positioning Canvas", "TEMPLATE", "https://www.upwork.com/resources")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "Why is focusing on a specific freelance niche effective for beginners?",
                            options = listOf(
                                "Clients immediately understand the exact problem you solve",
                                "It prevents you from ever learning new skills",
                                "It guarantees zero competition",
                                "It removes the need for a portfolio"
                            ),
                            correctIndex = 0L,
                            explanation = "Clear positioning builds instant trust and helps clients see your relevance."
                        )
                    )
                ),
                SeedLesson(
                    id = "fr_l2",
                    orderIndex = 1,
                    titleEn = "Writing Client Proposals That Convert",
                    titleHi = "क्लाइंट प्रपोजल लिखने की कला",
                    contentEn = "Keep proposals short and client-focused:\n1. Mention a specific detail from the client's brief.\n2. Share 1 relevant sample or quick improvement idea.\n3. Propose a clear deliverable, timeline, and a low-friction 10-minute call.",
                    contentHi = "प्रपोजल छोटा और क्लाइंट की समस्या पर केंद्रित रखें:\n1. क्लाइंट की जरूरत का जिक्र करें।\n2. अपना 1 मिलता-जुलता सैंपल या आइडिया दिखाएं।\n3. साफ समय-सीमा और 10 मिनट की बातचीत का प्रस्ताव दें।",
                    durationMinutes = 14,
                    materials = listOf(
                        LessonMaterial("Winning Proposal Checklist", "GUIDE", "https://www.fiverr.com/resources")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What should the first two lines of a freelance proposal focus on?",
                            options = listOf(
                                "The client's specific project goal and how you can help",
                                "A generic copy-pasted biography",
                                "Your full school history",
                                "Demanding immediate payment"
                            ),
                            correctIndex = 0L,
                            explanation = "Personalized openings prove you read the brief and understand the client's needs."
                        )
                    )
                ),
                SeedLesson(
                    id = "fr_l3",
                    orderIndex = 2,
                    titleEn = "Pricing, Milestones & Client Trust",
                    titleHi = "प्राइसिंग, माइलस्टोन और क्लाइंट भरोसा",
                    contentEn = "Always define scope in writing before starting: deliverables, revision count (e.g., 2 rounds), deadline, and milestone payment (e.g., 50% advance or platform escrow). Communicate progress proactively.",
                    contentHi = "काम शुरू करने से पहले लिखित में तय करें: क्या डिलीवर होगा, कितने बदलाव (Revisions) शामिल हैं, समय-सीमा और पेमेंट माइलस्टोन। क्लाइंट को समय-समय पर अपडेट देते रहें।",
                    durationMinutes = 11,
                    materials = listOf(
                        LessonMaterial("Simple Scope Agreement Guide", "TEMPLATE", "https://docs.google.com")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "How do you prevent 'scope creep' on a freelance project?",
                            options = listOf(
                                "Agree on exact deliverables and revision limits in writing upfront",
                                "Never ask the client for requirements",
                                "Avoid discussing deadlines",
                                "Skip milestones"
                            ),
                            correctIndex = 0L,
                            explanation = "Clear written deliverables and revision limits protect both you and the client."
                        )
                    )
                )
            )
        ),
        SeedCourse(
            id = "course_computer_skills",
            titleEn = "Essential Computer & Office Skills",
            titleHi = "ज़रूरी कंप्यूटर और ऑफिस स्किल्स",
            category = SkillCategory.COMPUTER_SKILLS,
            descriptionEn = "Become workplace-ready with spreadsheets (SUM, IF, VLOOKUP), clean presentations, cloud file management, and cyber safety.",
            descriptionHi = "स्प्रेडशीट फॉर्मूले (SUM, IF, VLOOKUP), प्रेजेंटेशन, क्लाउड डॉक्यूमेंट और ऑनलाइन सुरक्षा सीखकर ऑफिस के लिए तैयार बनें।",
            level = CourseLevel.BEGINNER,
            instructor = "Neha Deshmukh",
            durationLabel = "3 Weeks",
            rating = 4.7,
            lessons = listOf(
                SeedLesson(
                    id = "comp_l1",
                    orderIndex = 0,
                    titleEn = "Must-Know Spreadsheet Formulas",
                    titleHi = "ऑफिस के लिए ज़रूरी स्प्रेडशीट फॉर्मूले",
                    contentEn = "Master 5 formulas used daily in jobs:\n• =SUM(A2:A20) for totals\n• =AVERAGE(B2:B20) for mean values\n• =IF(C2>=60, \"Pass\", \"Retry\") for conditional checks\n• =COUNTIF(D2:D50, \"Completed\") for quick counts\n• =XLOOKUP / VLOOKUP to match records across tables.",
                    contentHi = "हर ऑफिस जॉब में काम आने वाले 5 फॉर्मूले:\n• =SUM() जोड़ने के लिए\n• =AVERAGE() औसत निकालने के लिए\n• =IF() शर्त के आधार पर परिणाम दिखाने के लिए\n• =COUNTIF() खास आइटम गिनने के लिए\n• =VLOOKUP / XLOOKUP डेटा मिलाने के लिए।",
                    durationMinutes = 15,
                    materials = listOf(
                        LessonMaterial("Google Sheets Function List", "GUIDE", "https://support.google.com/docs/table/25273")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "Which spreadsheet function counts cells that meet a specific condition?",
                            options = listOf("COUNTIF", "BOLD", "MERGE", "PRINT"),
                            correctIndex = 0L,
                            explanation = "COUNTIF counts only cells matching your given criterion."
                        )
                    )
                ),
                SeedLesson(
                    id = "comp_l2",
                    orderIndex = 1,
                    titleEn = "Cloud Collaboration & File Hygiene",
                    titleHi = "क्लाउड डॉक्यूमेंट और फाइल मैनेजमेंट",
                    contentEn = "Organize work cleanly in Google Drive or OneDrive using folder naming like '2026_ClientName_Deliverables'. Understand Viewer vs. Commenter vs. Editor permissions before sharing links.",
                    contentHi = "अपनी फाइलों को साफ फोल्डर नामों (जैसे 2026_Project_Name) में व्यवस्थित करें। लिंक शेयर करते समय Viewer, Commenter और Editor अनुमतियों का सही चुनाव करें।",
                    durationMinutes = 10,
                    materials = listOf(
                        LessonMaterial("Cloud Sharing Best Practices", "GUIDE", "https://support.google.com/drive")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "Which sharing permission lets someone read a document without modifying it?",
                            options = listOf("Viewer", "Owner", "Editor", "Admin"),
                            correctIndex = 0L,
                            explanation = "Viewer access allows reading without editing permissions."
                        )
                    )
                ),
                SeedLesson(
                    id = "comp_l3",
                    orderIndex = 2,
                    titleEn = "Digital Hygiene & Cyber Safety",
                    titleHi = "डिजिटल सुरक्षा और साइबर सेफ्टी",
                    contentEn = "Protect your career accounts:\n1. Turn on 2-Step Verification (2FA) on email and banking.\n2. Use unique passphrases via a password manager.\n3. Spot phishing links by checking the exact sender domain before clicking.",
                    contentHi = "अपने अकाउंट सुरक्षित रखें:\n1. ईमेल और बैंकिंग पर 2-स्टेप वेरिफिकेशन (2FA) चालू रखें।\n2. हर अकाउंट के लिए अलग मजबूत पासवर्ड रखें।\n3. अनजान लिंक पर क्लिक करने से पहले वेबसाइट का सही पता जांचें।",
                    durationMinutes = 10,
                    materials = listOf(
                        LessonMaterial("Google Safety Center", "GUIDE", "https://safety.google")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What is the strongest first step to protect your email and work accounts?",
                            options = listOf(
                                "Enable Two-Factor Authentication (2FA) and unique passwords",
                                "Use '123456' everywhere so you don't forget",
                                "Share passwords over public Wi-Fi",
                                "Click every urgent prize link"
                            ),
                            correctIndex = 0L,
                            explanation = "2FA adds a crucial second layer of protection even if a password leaks."
                        )
                    )
                )
            )
        ),
        SeedCourse(
            id = "course_entrepreneurship",
            titleEn = "Startup & Entrepreneurship Blueprint",
            titleHi = "स्टार्टअप और एंटरप्रेन्योरशिप ब्लूप्रिंट",
            category = SkillCategory.ENTREPRENEURSHIP,
            descriptionEn = "Validate a real customer problem, launch a low-cost MVP, calculate unit economics, and pitch your venture clearly.",
            descriptionHi = "असली ग्राहक समस्या की जांच करें, कम खर्च में MVP लॉन्च करें, मुनाफे का गणित समझें और आत्मविश्वास से पिच करें।",
            level = CourseLevel.INTERMEDIATE,
            instructor = "Siddharth Nair",
            durationLabel = "4 Weeks",
            rating = 4.9,
            lessons = listOf(
                SeedLesson(
                    id = "ent_l1",
                    orderIndex = 0,
                    titleEn = "Problem Discovery & Customer Interviews",
                    titleHi = "समस्या की पहचान और ग्राहक बातचीत",
                    contentEn = "Startups fail when they build products nobody needs. Before spending money, talk to 15 target customers. Ask about their recent pain points and what they already pay for—avoid leading 'Would you like my idea?' questions.",
                    contentHi = "बिना जांच किए पैसा न लगाएं। पहले 15 संभावित ग्राहकों से बात करें—उनकी असली परेशानी और मौजूदा खर्च के बारे में पूछें, केवल अपनी तारीफ न सुनें।",
                    durationMinutes = 13,
                    materials = listOf(
                        LessonMaterial("Lean Validation Interview Script", "GUIDE", "https://startup.google.com")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What is the smartest first step before building a startup product?",
                            options = listOf(
                                "Talk to target customers to validate a real painful problem",
                                "Rent an expensive office immediately",
                                "Print 10,000 flyers before testing demand",
                                "Ignore customer feedback"
                            ),
                            correctIndex = 0L,
                            explanation = "Validating real demand early saves time, money, and effort."
                        )
                    )
                ),
                SeedLesson(
                    id = "ent_l2",
                    orderIndex = 1,
                    titleEn = "Launching a Low-Cost MVP",
                    titleHi = "कम खर्च में MVP लॉन्च करना",
                    contentEn = "An MVP (Minimum Viable Product) is the simplest version that delivers core value to early users—such as a WhatsApp catalog, landing page, or pilot workshop—so you learn from real payments fast.",
                    contentHi = "MVP (Minimum Viable Product) आपके आइडिया का सबसे सरल संस्करण है जिसे आप कम समय और कम लागत में लॉन्च करके असली ग्राहकों से सीख सकें।",
                    durationMinutes = 12,
                    materials = listOf(
                        LessonMaterial("MVP Planning Worksheet", "TEMPLATE", "https://startup.google.com")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What does MVP stand for in entrepreneurship?",
                            options = listOf(
                                "Minimum Viable Product",
                                "Maximum Venture Profit",
                                "Monthly Vendor Plan",
                                "Market Value Percentage"
                            ),
                            correctIndex = 0L,
                            explanation = "An MVP tests core customer value quickly with minimal upfront cost."
                        )
                    )
                ),
                SeedLesson(
                    id = "ent_l3",
                    orderIndex = 2,
                    titleEn = "Unit Economics & Simple Pitching",
                    titleHi = "यूनिट इकोनॉमिक्स और सरल पिच",
                    contentEn = "Know two numbers cold: CAC (Cost to Acquire a Customer) and Gross Margin per sale. When pitching, cover 4 points in 60 seconds: Problem, Solution, Early Traction, and Why Now.",
                    contentHi = "दो आंकड़े हमेशा याद रखें: एक ग्राहक लाने का खर्च (CAC) और हर बिक्री पर शुद्ध मार्जिन। 60 सेकंड की पिच में 4 बातें बताएं: समस्या, समाधान, शुरुआती परिणाम और आगे की योजना।",
                    durationMinutes = 12,
                    materials = listOf(
                        LessonMaterial("1-Page Startup Pitch Outline", "TEMPLATE", "https://slides.google.com")
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "What does CAC measure for a growing business?",
                            options = listOf(
                                "Customer Acquisition Cost — how much it costs to win one paying customer",
                                "Company Annual Celebration budget",
                                "Computer Access Code",
                                "Credit Account Charge"
                            ),
                            correctIndex = 0L,
                            explanation = "Healthy businesses ensure customer lifetime value clearly exceeds CAC."
                        )
                    )
                )
            )
        )
    )

    val starterDailyTasks: List<SeedDailyTask> = listOf(
        SeedDailyTask(
            id = "task_ai_prompt",
            titleEn = "Practice writing 1 R-C-T-F prompt in AI Tutor",
            titleHi = "AI ट्यूटर में 1 R-C-T-F प्रॉम्प्ट लिखने का अभ्यास करें",
            category = SkillCategory.AI_TOOLS_PROMPTING,
            xpReward = 25
        ),
        SeedDailyTask(
            id = "task_comm_star",
            titleEn = "Draft a 60-second self-introduction using STAR",
            titleHi = "STAR तरीके से अपना 60 सेकंड का परिचय तैयार करें",
            category = SkillCategory.COMMUNICATION_SKILLS,
            xpReward = 20
        ),
        SeedDailyTask(
            id = "task_dm_keywords",
            titleEn = "List 5 Google search keywords for a local business",
            titleHi = "किसी लोकल बिज़नेस के लिए 5 गूगल कीवर्ड लिखें",
            category = SkillCategory.DIGITAL_MARKETING,
            xpReward = 20
        ),
        SeedDailyTask(
            id = "task_design_audit",
            titleEn = "Analyze typography & contrast on 2 brand posters",
            titleHi = "2 ब्रांड पोस्टर के रंग और फॉन्ट का विश्लेषण करें",
            category = SkillCategory.GRAPHIC_DESIGNING,
            xpReward = 15
        ),
        SeedDailyTask(
            id = "task_sheet_formula",
            titleEn = "Review SUM, IF, and COUNTIF spreadsheet formulas",
            titleHi = "SUM, IF और COUNTIF स्प्रेडशीट फॉर्मूले दोहराएं",
            category = SkillCategory.COMPUTER_SKILLS,
            xpReward = 20
        )
    )
}
