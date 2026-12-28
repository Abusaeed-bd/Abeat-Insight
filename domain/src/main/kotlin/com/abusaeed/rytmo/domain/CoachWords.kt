package com.abusaeed.rytmo.domain

/** A sentence in both languages of the app. */
data class Words(val en: String, val bn: String)

data class Answer(val label: Words, val reply: Words)

data class Wording(val question: Words, val answers: List<Answer>)

/** The wording of every question, as agreed in the question table. */
object CoachWords {
    fun of(question: CoachQuestion): Wording = when (question) {
        CoachQuestion.DIZZY_IN_HEAT -> Wording(
            Words("Feeling dizzy or sick in this heat?", "গরমে মাথা ঘোরা বা বমি ভাব লাগছে?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Get into shade, drink water and get medical help now. Call 999 for fainting, no sweating or confused talk.", "এখনই ছায়ায় বসে পানি খান আর চিকিৎসা সহায়তা নিন। অজ্ঞান ভাব, ঘাম বন্ধ বা এলোমেলো কথা হলে ৯৯৯-এ ফোন করুন।")),
                Answer(Words("No", "না"), Words("Good. Keep drinking water.", "ভালো। পানি খেতে থাকুন।")),
            ),
        )
        CoachQuestion.DRIVE_CAREFULLY -> Wording(
            Words("You slept very little. Take care if you ride or drive today. If you feel sleepy, stop and rest.", "কাল রাতে ঘুম খুব কম হয়েছে। আজ বাইক বা গাড়ি চালালে সাবধান। ঝিম লাগলে থেমে বিশ্রাম নিন।"),
            listOf(
                Answer(Words("Okay", "ঠিক আছে"), Words("Stay safe.", "নিরাপদে থাকুন।")),
                Answer(Words("Not riding today", "আজ চালাব না"), Words("Good call.", "ভালো সিদ্ধান্ত।")),
            ),
        )
        CoachQuestion.DID_YOU -> Wording(
            Words("Did you manage what you planned yesterday?", "কাল যা ঠিক করেছিলেন, করতে পেরেছেন?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Great! Try again today.", "দারুণ! আজও চেষ্টা করুন।")),
                Answer(Words("Partly", "কিছুটা"), Words("Good start.", "ভালো শুরু।")),
                Answer(Words("No", "না"), Words("No problem, today's a new go.", "সমস্যা নেই, আজ আবার।")),
            ),
        )
        CoachQuestion.MONTH_OF_BAD_SLEEP -> Wording(
            Words("Sleep has been a problem for a month. It's a good idea to talk to a doctor. Shall I make your report?", "এক মাস ধরে ঘুমের সমস্যা চলছে। এবার একজন ডাক্তারের সাথে কথা বলা ভালো। ঘুমের রিপোর্ট বানিয়ে দেব?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("You can show this report to your doctor.", "রিপোর্টটা ডাক্তারকে দেখাতে পারবেন।")),
                Answer(Words("Later", "পরে"), Words("Okay, I'll show this again in a week.", "ঠিক আছে, সাত দিন পরে আবার দেখাব।")),
            ),
        )
        CoachQuestion.MONTH_TIRED -> Wording(
            Words("You've been tired for over four weeks. Please talk to a doctor.", "চার সপ্তাহের বেশি ক্লান্তি চলছে। একজন ডাক্তারের সাথে কথা বলা ভালো।"),
            listOf(
                Answer(Words("Make report", "রিপোর্ট বানাও"), Words("Take the report with you.", "রিপোর্টটা সাথে নিয়ে যান।")),
                Answer(Words("Later", "পরে"), Words("I'll show this again in a week.", "সাত দিন পরে আবার দেখাব।")),
            ),
        )
        CoachQuestion.TIRED_DESPITE_SLEEP -> Wording(
            Words("You're sleeping but still feeling tired. Has anyone mentioned loud snoring or gasping in your sleep?", "ঘুমিয়েও ক্লান্ত লাগছে বলছেন। ঘুমের মধ্যে জোরে নাক ডাকা বা দম আটকানোর কথা কেউ বলেছে?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Please see a doctor. This needs checking.", "একবার ডাক্তার দেখান। এটা পরীক্ষা করা দরকার।")),
                Answer(Words("No", "না"), Words("Okay, let's watch a few more days.", "ঠিক আছে, আরও কয়েক দিন দেখি।")),
                Answer(Words("Not sure", "জানি না"), Words("Ask someone at home to listen.", "বাসার কাউকে খেয়াল করতে বলুন।")),
            ),
        )
        CoachQuestion.LONG_BAD_SLEEP -> Wording(
            Words("Your sleep hasn't been right for many days. It can affect mood, appetite and immunity. What bothers you most?", "অনেক দিন ধরে ঘুম ঠিক হচ্ছে না। মন, খিদে আর রোগ প্রতিরোধে প্রভাব পড়তে পারে। কোনটা বেশি ভোগাচ্ছে?"),
            listOf(
                Answer(Words("Worry", "চিন্তা"), Words("Talk to someone close. A short walk in the day may help.", "কাছের কারও সাথে কথা বলুন। দিনে একটু হাঁটুন।")),
                Answer(Words("Work hours", "কাজের সময়"), Words("When you can, try to go to bed at a set time.", "যেদিন পারেন, অন্তত একটা নির্দিষ্ট সময়ে শোয়ার চেষ্টা করুন।")),
                Answer(Words("Feeling unwell", "শরীর খারাপ"), Words("If it doesn't ease in a few days, see a doctor.", "কষ্টটা কয়েক দিনে না কমলে ডাক্তার দেখান।")),
            ),
        )
        CoachQuestion.NOT_RECOVERED -> Wording(
            Words("Your body doesn't seem fully refreshed. Any fever, cold or feeling unwell?", "শরীর আজ পুরো চাঙ্গা হয়নি মনে হচ্ছে। জ্বর-সর্দি বা শরীর খারাপ লাগছে?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Rest and drink water. If it gets worse, see a doctor.", "আজ বিশ্রাম নিন, পানি খান। কষ্ট বাড়লে ডাক্তার দেখান।")),
                Answer(Words("No", "না"), Words("Then ease off heavy effort today.", "তাহলে আজ ভারী পরিশ্রম একটু কম করুন।")),
            ),
        )
        CoachQuestion.REST_AFTER_EFFORT -> Wording(
            Words("Yesterday was hard work and your body hasn't fully recovered. Take it easy today.", "কাল অনেক পরিশ্রম হয়েছে আর শরীর পুরো ফেরেনি। আজ হালকা থাকুন।"),
            listOf(
                Answer(Words("Okay", "ঠিক আছে"), Words("Rest is part of training.", "বিশ্রামও ব্যায়ামের অংশ।")),
                Answer(Words("I feel fine", "ভালো লাগছে"), Words("Still, listen to your body if you do something heavy.", "তবু ভারী কিছু করলে শরীরের কথা শুনুন।")),
            ),
        )
        CoachQuestion.NOT_GOOD_FOR_DAYS -> Wording(
            Words("You've said you haven't felt good for some days. Have you talked to someone close?", "কয়েকদিন ধরে ভালো লাগছে না বলছেন। কাছের কারও সাথে কথা বলেছেন?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Well done. If it goes on for over two weeks, see a doctor or counsellor.", "ভালো করেছেন। দুই সপ্তাহের বেশি চললে ডাক্তার বা মনোবিদ দেখান।")),
                Answer(Words("No", "না"), Words("Call one person you trust today.", "আজ বিশ্বস্ত একজনকে একটা ফোন দিন।")),
            ),
        )
        CoachQuestion.THREE_SHORT_NIGHTS -> Wording(
            Words("You've slept less than you need for three nights. You may feel drowsy, headachy or irritable. What's behind it?", "গত তিন রাত ঘুম কম হচ্ছে। ঝিমুনি, মাথাব্যথা বা মেজাজ খিটখিটে লাগতে পারে। কী কারণে?"),
            listOf(
                Answer(Words("Heat / mosquitoes", "গরম / মশা"), Words("Try to keep the bedroom cool, dark and mosquito-free.", "শোয়ার ঘর যতটা পারেন ঠান্ডা, অন্ধকার আর মশামুক্ত রাখুন।")),
                Answer(Words("Phone", "মোবাইল"), Words("Put the phone away an hour before bed tonight.", "আজ শোয়ার ১ ঘণ্টা আগে ফোন দূরে রাখুন।")),
                Answer(Words("Worry", "চিন্তা"), Words("Write your thoughts down, then take a few slow breaths.", "মাথার কথাগুলো কাগজে লিখে রাখুন, তারপর ধীরে কয়েকবার শ্বাস নিন।")),
            ),
        )
        CoachQuestion.THREE_TIRED_DAYS -> Wording(
            Words("You've felt tired for three days. What seems to be the main thing?", "তিন দিন ধরে ক্লান্ত বলছেন। কোনটা বেশি মনে হচ্ছে?"),
            listOf(
                Answer(Words("Short sleep", "ঘুম কম"), Words("Try going to bed half an hour earlier.", "আজ আধা ঘণ্টা আগে শোয়ার চেষ্টা করুন।")),
                Answer(Words("Heavy work", "কাজ বেশি"), Words("Take short breaks during work.", "কাজের ফাঁকে ছোট বিরতি নিন।")),
                Answer(Words("Unwell", "শরীর খারাপ"), Words("Rest. If it doesn't ease, see a doctor.", "বিশ্রাম নিন। না কমলে ডাক্তার দেখান।")),
            ),
        )
        CoachQuestion.STRESSED_NOW -> Wording(
            Words("You seem a bit stressed. Try 1 minute of breathing?", "একটু চাপে আছেন মনে হচ্ছে। ১ মিনিট শ্বাসের ব্যায়াম করবেন?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("The breathing exercise is at the bottom of the Activity page.", "শ্বাসের ব্যায়াম Activity পাতার নিচের দিকে আছে।")),
                Answer(Words("Not now", "এখন না"), Words("Okay.", "ঠিক আছে।")),
            ),
        )
        CoachQuestion.BUSY_AFTERNOONS -> Wording(
            Words("Afternoons have felt a bit restless lately. What's usually going on then?", "কয়েকদিন বিকেলে একটু অস্থির যাচ্ছে। ওই সময় কী থাকে?"),
            listOf(
                Answer(Words("Work pressure", "কাজের চাপ"), Words("Get up and walk for 5 minutes between tasks.", "কাজের ফাঁকে ৫ মিনিট উঠে হাঁটুন।")),
                Answer(Words("Commute / traffic", "যাতায়াত / জ্যাম"), Words("Breathe out slowly, five times.", "ধীরে ৫ বার লম্বা করে শ্বাস ছাড়ুন।")),
                Answer(Words("Not sure", "জানি না"), Words("I'll keep an eye on that time for a few days.", "আগামী কয়েক দিন ওই সময়টা খেয়াল করব।")),
            ),
        )
        CoachQuestion.FEELING_HOT -> Wording(
            Words("It's very hot today. Drink at least a cup of water every hour and avoid the midday sun.", "আজ খুব গরম। ঘণ্টায় অন্তত এক কাপ পানি খান, দুপুরের রোদ এড়ান।"),
            listOf(
                Answer(Words("Okay", "ঠিক আছে"), Words("Take an umbrella or a hat outside.", "বাইরে গেলে ছাতা বা টুপি নিন।")),
                Answer(Words("I work outside", "বাইরে কাজ"), Words("Rest in the shade and keep water with you. If a doctor has limited your water, follow that.", "ছায়ায় বিরতি নিন, পানি সাথে রাখুন। ডাক্তার পানি মেপে খেতে বললে সেটাই মানুন।")),
            ),
        )
        CoachQuestion.BROKEN_SLEEP -> Wording(
            Words("Your sleep seems to be breaking often. What wakes you?", "রাতে ঘুম বারবার ভাঙছে মনে হচ্ছে। কিসে ভাঙে?"),
            listOf(
                Answer(Words("Toilet", "টয়লেট"), Words("Go easy on water and tea just before bed, but drink enough in the day.", "শোয়ার ঠিক আগে বেশি পানি বা চা খাবেন না। দিনে ঠিকমতো খান।")),
                Answer(Words("Heat / noise", "গরম / শব্দ"), Words("Keep air moving in the room and cut noise if you can.", "ঘরে বাতাস চলাচল রাখুন, পারলে শব্দ কমান।")),
                Answer(Words("Not sure", "জানি না"), Words("Let's watch it for 7 days and look for a pattern.", "৭ দিন খেয়াল রাখি, তাহলে ধরন বের হবে।")),
            ),
        )
        CoachQuestion.SCREEN_AT_NIGHT -> Wording(
            Words("You used your phone for a long time late last night. What for?", "কাল গভীর রাতে অনেকক্ষণ ফোন চালিয়েছেন। কী করছিলেন?"),
            listOf(
                Answer(Words("Scrolling or videos", "ভিডিও বা স্ক্রল"), Words("Late screens can push sleep back and leave you tired. Tonight, charge the phone away from the bed and stop 30 minutes before sleep.", "রাতে স্ক্রিন ঘুম পিছিয়ে দিতে পারে, পরদিন ক্লান্ত লাগে। আজ ফোনটা বিছানা থেকে দূরে চার্জে দিন, ঘুমের ৩০ মিনিট আগে রেখে দিন।")),
                Answer(Words("Work or a call", "কাজ বা ফোনে কথা"), Words("Sometimes it can't be helped. Lower the brightness, and give sleep a little more room tonight.", "কখনো উপায় থাকে না। উজ্জ্বলতা কমিয়ে রাখুন, আর আজ ঘুমের জন্য একটু বেশি সময় রাখুন।")),
                Answer(Words("Don't ask this", "এটা আর জিজ্ঞেস করবেন না"), Words("Okay, I won't ask this again.", "ঠিক আছে, এটা আর জিজ্ঞেস করব না।")),
            ),
        )
        CoachQuestion.SCREEN_A_LOT -> Wording(
            Words("Yesterday your screen was on for over 6 hours. It can tire the eyes and neck and cut into sleep and walking. Want to cut down?", "কাল ৬ ঘণ্টার বেশি স্ক্রিন চলেছে। এতে চোখ ও ঘাড়ে চাপ পড়তে পারে, ঘুম আর হাঁটাচলাও কমে। কমাতে চান?"),
            listOf(
                Answer(Words("Yes, how?", "হ্যাঁ, কীভাবে?"), Words("Try one today: turn off notifications you don't need, keep the phone away at meals, or walk 10 minutes instead of scrolling.", "আজ যে কোনো একটা করুন: অপ্রয়োজনীয় notification বন্ধ করুন, খাওয়ার সময় ফোন দূরে রাখুন, বা স্ক্রল না করে ১০ মিনিট হাঁটুন।")),
                Answer(Words("It was for work", "কাজের জন্য"), Words("Every 20 minutes, look at something far away for 20 seconds, and stand up now and then.", "প্রতি ২০ মিনিটে ২০ সেকেন্ড দূরের কিছুর দিকে তাকান, মাঝে মাঝে উঠে দাঁড়ান।")),
                Answer(Words("Don't ask this", "এটা আর জিজ্ঞেস করবেন না"), Words("Okay, I won't ask this again.", "ঠিক আছে, এটা আর জিজ্ঞেস করব না।")),
            ),
        )
        CoachQuestion.BAD_NIGHT -> Wording(
            Words("You didn't sleep well last night. Did you eat late or heavy?", "কাল রাতে ঘুম ভালো হয়নি। দেরি করে বা ভারী খেয়েছিলেন?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Tonight, try a lighter meal at least 2 hours before bed.", "আজ শোয়ার অন্তত ২ ঘণ্টা আগে হালকা খেয়ে দেখুন।")),
                Answer(Words("No", "না"), Words("Okay, noted.", "ঠিক আছে, মনে রাখলাম।")),
            ),
        )
        CoachQuestion.LONG_NAP -> Wording(
            Words("Long naps in the day? They can make it harder to sleep at night.", "দিনে লম্বা ঘুম দিচ্ছেন? তাতে রাতে ঘুম আসতে দেরি হতে পারে।"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Try to keep naps within 20 minutes.", "দিনের ঘুম ২০ মিনিটের মধ্যে রাখার চেষ্টা করুন।")),
                Answer(Words("No", "না"), Words("Alright.", "আচ্ছা।")),
            ),
        )
        CoachQuestion.LATE_LAST_NIGHT -> Wording(
            Words("You fell asleep late last night. Did you have tea or coffee after the afternoon?", "কাল ঘুমাতে দেরি হয়েছে। বিকেলের পর চা-কফি খেয়েছিলেন?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Try none after lunch today. I'll ask tomorrow.", "আজ দুপুরের পর চা-কফি না খেয়ে দেখুন। কাল জিজ্ঞেস করব।")),
                Answer(Words("No", "না"), Words("Okay, let's look for another reason.", "আচ্ছা। তাহলে অন্য কারণ খুঁজব।")),
            ),
        )
        CoachQuestion.UNEVEN_BEDTIME -> Wording(
            Words("Your bedtime changes a lot from day to day. Want to pick one time?", "ঘুমাতে যাওয়ার সময় একেক দিন একেক রকম হচ্ছে। একটা সময় ঠিক করবেন?"),
            listOf(
                Answer(Words("11 pm", "রাত ১১টা"), Words("Okay, I'll remind you before 11 pm.", "ঠিক আছে, রাত ১১টার আগে মনে করিয়ে দেব।")),
                Answer(Words("Midnight", "রাত ১২টা"), Words("Okay, I'll remind you before midnight.", "ঠিক আছে, রাত ১২টার আগে মনে করিয়ে দেব।")),
                Answer(Words("Not now", "এখন না"), Words("No problem, we'll look later.", "সমস্যা নেই, পরে দেখব।")),
            ),
        )
        CoachQuestion.LATE_ON_DAYS_OFF -> Wording(
            Words("You get up much later on days off. That can make the next night harder. Keep a similar wake time?", "ছুটির দিনে অনেক দেরিতে উঠছেন। এতে পরের রাতে ঘুম আসতে দেরি হতে পারে। ছুটিতেও কাছাকাছি সময়ে উঠবেন?"),
            listOf(
                Answer(Words("I'll try", "চেষ্টা করব"), Words("Within an hour of your usual time is a good aim.", "ছুটির দিনে ১ ঘণ্টার বেশি দেরি না করাই ভালো।")),
                Answer(Words("That's my rest", "ছুটিতে ঘুমাই"), Words("Fine. Going to bed earlier helps even more.", "ঠিক আছে। আগে শুতে পারলে সেটা আরও ভালো।")),
            ),
        )
        CoachQuestion.SMOKE_BEFORE_BED -> Wording(
            Words("Do you smoke or chew tobacco before bed?", "রাতে শোয়ার আগে সিগারেট বা জর্দা খান?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Nicotine can disturb sleep. Try stopping at least 2 hours before bed.", "এগুলোর নিকোটিন ঘুম নষ্ট করতে পারে। অন্তত শোয়ার ২ ঘণ্টা আগে থেকে বন্ধ রাখুন।")),
                Answer(Words("No", "না"), Words("Good.", "ভালো।")),
                Answer(Words("Rather not say", "বলতে চাই না"), Words("Okay, I won't ask again.", "ঠিক আছে, আর জিজ্ঞেস করব না।")),
            ),
        )
        CoachQuestion.SITTING_LONG -> Wording(
            Words("You've been sitting for a long while. A 5-minute walk?", "অনেকক্ষণ টানা বসে আছেন। ৫ মিনিট হেঁটে আসবেন?"),
            listOf(
                Answer(Words("Going", "যাচ্ছি"), Words("Great.", "দারুণ।")),
                Answer(Words("Later", "পরে"), Words("I'll show this again in half an hour.", "আধা ঘণ্টা পরে আবার দেখাব।")),
                Answer(Words("Not today", "আজ আর না"), Words("Okay.", "ঠিক আছে।")),
            ),
        )
        CoachQuestion.LITTLE_WATER -> Wording(
            Words("Looks like you've had little water today. A glass now?", "আজ পানি কম খাওয়া হয়েছে মনে হচ্ছে। এখন এক গ্লাস খাবেন?"),
            listOf(
                Answer(Words("Drinking", "খাচ্ছি"), Words("Good.", "ভালো।")),
                Answer(Words("Didn't log", "হিসাব রাখিনি"), Words("Okay. If your urine is dark yellow, drink more.", "ঠিক আছে, প্রস্রাব গাঢ় হলুদ হলে পানি বাড়ান।")),
            ),
        )
        CoachQuestion.NO_NIGHT_DATA -> Wording(
            Words("I didn't get last night's data. Was the band off?", "রাতের ডাটা পাইনি। ব্যান্ড খুলে রেখেছিলেন?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Wear it at night and I can tell you about your sleep.", "রাতে পরে থাকলে ঘুমের খবর দিতে পারব।")),
                Answer(Words("No charge", "চার্জ ছিল না"), Words("Charging while you bathe makes night wear easy.", "গোসলের সময় চার্জে দিলে রাতে পরা সহজ হয়।")),
                Answer(Words("I wore it", "পরেছিলাম"), Words("Let's check the connection.", "তাহলে সংযোগটা দেখি।")),
            ),
        )
        CoachQuestion.WEIGH_TODAY -> Wording(
            Words("No weight entry for seven days. Weigh today?", "সাত দিন হলো ওজন দেননি। আজ মাপবেন?"),
            listOf(
                Answer(Words("Add now", "এখন দিই"), Words("Add your weight on the Body page.", "Body পাতায় ওজন লিখুন।")),
                Answer(Words("Later", "পরে"), Words("Okay.", "ঠিক আছে।")),
                Answer(Words("Don't remind me", "মনে করাবে না"), Words("Okay, turned off.", "ঠিক আছে, বন্ধ করলাম।")),
            ),
        )
        CoachQuestion.WEIGHT_UP -> Wording(
            Words("Your weight is up a little over four weeks. Want to work on it?", "গত চার সপ্তাহে ওজন কিছুটা বেড়েছে। এ নিয়ে কাজ করতে চান?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Start by adding a 15-minute walk a day.", "দিনে ১৫ মিনিট হাঁটা যোগ করে শুরু করুন।")),
                Answer(Words("No", "না"), Words("Okay, I won't ask again.", "ঠিক আছে, আর জিজ্ঞেস করব না।")),
            ),
        )
        CoachQuestion.WEIGHT_DOWN -> Wording(
            Words("Your weight is down a little. Are you trying to lose weight?", "ওজন কিছুটা কমেছে। আপনি কি কমানোর চেষ্টা করছেন?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Fine. Slow is better.", "ঠিক আছে। ধীরে কমানোই ভালো।")),
                Answer(Words("No", "না"), Words("If weight keeps dropping without trying, see a doctor.", "চেষ্টা ছাড়া ওজন কমতে থাকলে ডাক্তার দেখান।")),
            ),
        )
        CoachQuestion.SLEPT_BETTER -> Wording(
            Words("You slept better this week. What changed?", "এই সপ্তাহে ঘুম আগের চেয়ে ভালো হচ্ছে। কী বদলালেন?"),
            listOf(
                Answer(Words("Earlier to bed", "আগে শুয়েছি"), Words("Great, keep it going.", "দারুণ, এটাই চালিয়ে যান।")),
                Answer(Words("Less phone", "ফোন কম"), Words("Good choice. Noted.", "ভালো সিদ্ধান্ত। মনে রাখলাম।")),
                Answer(Words("Not sure", "জানি না"), Words("Whatever you're doing, keep doing it.", "যা করছেন তা-ই চালিয়ে যান।")),
            ),
        )
        CoachQuestion.GOAL_REACHED -> Wording(
            Words("You reached your step goal. Great! How do you feel?", "আজ হাঁটার লক্ষ্য পূরণ হয়েছে। দারুণ! কেমন লাগছে?"),
            listOf(
                Answer(Words("Good", "ভালো"), Words("Keep it up.", "এভাবেই চলুক।")),
                Answer(Words("Tired", "ক্লান্ত"), Words("Turn in a bit earlier tonight.", "আজ একটু আগে শুয়ে পড়ুন।")),
            ),
        )
        CoachQuestion.WALKED_LESS -> Wording(
            Words("You walked less this week. Try 10 minutes a day from tomorrow?", "এই সপ্তাহে হাঁটা কম হয়েছে। কাল থেকে দিনে ১০ মিনিট হাঁটবেন?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Starting small is best. I'll ask tomorrow.", "ছোট করে শুরু করাই ভালো। কাল জিজ্ঞেস করব।")),
                Answer(Words("Hard", "কঠিন"), Words("Start with 5 minutes. Some is better than none.", "দিনে ৫ মিনিট দিয়েই শুরু করুন। কিছু না করার চেয়ে ভালো।")),
            ),
        )
        CoachQuestion.EARLIER_NIGHTS_HELP -> Wording(
            Words("You feel better after earlier nights. Try it for 7 days?", "আগে ঘুমানো দিনগুলোর পরদিন আপনার ভালো লাগছে। ৭ দিন পরীক্ষা করবেন?"),
            listOf(
                Answer(Words("Let's do it", "করব"), Words("Good. I'll ask tomorrow.", "ভালো। কাল জিজ্ঞেস করব।")),
                Answer(Words("Later", "পরে"), Words("Okay.", "ঠিক আছে।")),
            ),
        )
        CoachQuestion.ACTIVE_TIME -> Wording(
            Words("Adults need at least 150 minutes of brisk activity a week. Can you add a little more?", "বড়দের সপ্তাহে অন্তত ১৫০ মিনিট দ্রুত হাঁটার মতো ব্যায়াম দরকার। এই সপ্তাহে কি আর একটু পারবেন?"),
            listOf(
                Answer(Words("I can", "পারব"), Words("Split it: 20 to 30 minutes a day.", "ভাগ করে নিন: দিনে ২০–৩০ মিনিট।")),
                Answer(Words("Busy", "ব্যস্ত"), Words("Even a little counts.", "অল্প হলেও কিছু করুন।")),
            ),
        )
        CoachQuestion.MUSCLES -> Wording(
            Words("Muscle exercise two days a week is good for you. Do you do any?", "সপ্তাহে দুই দিন পেশির ব্যায়াম শরীরের জন্য ভালো। করেন?"),
            listOf(
                Answer(Words("Yes", "হ্যাঁ"), Words("Great.", "দারুণ।")),
                Answer(Words("No", "না"), Words("You can start at home with squats or wall push-ups.", "ঘরেই ওঠ-বস বা দেয়ালে ভর দিয়ে পুশ-আপ দিয়ে শুরু করতে পারেন।")),
            ),
        )
        CoachQuestion.FIRST_GOAL -> Wording(
            Words("What would you like to improve most?", "কোনটা সবচেয়ে ভালো করতে চান?"),
            listOf(
                Answer(Words("Sleep", "ঘুম"), Words("I'll watch sleep more closely.", "ঘুমের দিকে বেশি নজর দেব।")),
                Answer(Words("Stress / mood", "চাপ / মন"), Words("I'll watch stress more closely.", "চাপের দিকে বেশি নজর দেব।")),
                Answer(Words("Fitness", "ফিটনেস"), Words("I'll watch activity more closely.", "হাঁটাচলার দিকে বেশি নজর দেব।")),
            ),
        )
        CoachQuestion.GOOD_THING -> Wording(
            Words("What was one good thing today?", "আজকের একটা ভালো জিনিস কী ছিল?"),
            listOf(
                Answer(Words("Family", "পরিবার"), Words("Lovely. Noted.", "সুন্দর। মনে রাখলাম।")),
                Answer(Words("Work", "কাজ"), Words("Good to hear.", "ভালো লাগল শুনে।")),
                Answer(Words("Me time", "নিজের সময়"), Words("Time for yourself matters.", "নিজের জন্য সময় রাখা ভালো।")),
            ),
        )
    }
}
