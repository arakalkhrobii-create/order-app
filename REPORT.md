# Report - 202310877

> اكتب الإجابات بكلماتك أنت وبالأرقام الحقيقية اللي شفتها. (Write in your own words, with the real numbers you saw.)

## 1. Which defect did you find first, and which test exposed it? What was the fix?
- First defect found: ...
- Test that exposed it: ...
- Fix: ...
- Second defect: ...

## 2. Which level gave feedback fastest / slowest? (times)
- Unit tests: ... s
- API tests: ... s
- UI tests: ... s

## 3. Why do UI tests run last? What if the order were reversed?
...

## 4. What did you change so the tests run on the pipeline, not only on your machine?
...

## 5. One flaky / unexpectedly failing test - what caused it?
...
# التقرير - 202310877

## 1. أي خطأ لقيته أول؟ وأي اختبار كشفه؟ وشو كان الحل؟

لاحظت الخطأ الأول بإيدي قبل ما أكتب أي اختبار. فتحت فورم الطلب وكتبت الكمية 0، فظهرت الرسالة "Order PAID - total 0". حسب الـ README الكمية لازم تكون أكبر من صفر، فالطلب كان لازم ينرفض.

بعدين كشفت اختبارات الـ unit الخطأين. اختبار `quantityZero_isRejected` فشل برسالة "Expected IllegalArgumentException to be thrown, but nothing was thrown". 
السبب بـ `OrderService`: الشرط كان `quantity < 0` فالصفر كان يمرّ. غيّرته إلى `quantity <= 0`.

الخطأ الثاني كشفه اختبار `subtotalExactly100_hasNoDiscount`، وفشل برسالة "expected 100.0 but was 90.0". الكود كان يستخدم `subtotal >= 100`، فالمجموع 100 بالضبط كان ياخد خصم 10%، 
بينما الـ README بتقول الخصم فقط لما المجموع أكبر من 100. غيّرته إلى `subtotal > 100`. بعد الإصلاحين نجحت كل اختبارات الـ unit (18 اختبار).

## 2. أي مستوى أعطى feedback أسرع؟ وأي مستوى كان الأبطأ؟

اختبارات الـ unit كانت الأسرع. على جهازي أخد `mvn clean test` من 4 إلى 9 ثواني تقريباً، والاختبارات نفسها خلصت بأقل من ثانية.

على GitHub Actions كانت الأوقات: unit-tests 26 ثانية، api-tests 18 ثانية، ui-tests 29 ثانية، يعني حوالي دقيقة ونص بالمجموع. الـ UI كان الأبطأ لأنو لازم ينزّل Chromium ويشغّل متصفح.
 وقت الـ unit على GitHub (26 ثانية) ظهر أطول لأنو بيجهّز Java 25 وبينزّل مكتبات Maven على جهاز نظيف.

## 3. ليش اختبارات الـ UI بتشتغل آخر شي؟ وشو بيصير بوقت الـ pipeline لو عكسنا الترتيب؟

اختبارات الـ UI هي الأغلى: بتحتاج الـ backend شغال، ومتصفح منزّل، وبتعتمد على إنو كل شي تحتها يشتغل. لو في خطأ بسيط، اختبار unit أو API بيكشفو أسرع وأرخص، فما في سبب نبدأ بمتصفح.

شفت هاد بالفشل المقصود. غيّرت POST /api/orders ليرجّع 200 بدل 201، فـ job الـ api-tests فشل وما بدأ ui-tests أبداً، يعني الـ pipeline ما ضيّع وقت على Chromium والمتصفح. 
لو عكسنا الترتيب، كل فشل كان رح ينعرف بعد أبطأ job، فالـ pipeline رح ياخد وقت أطول ليعطينا الخبر.

## 4. شو لازم تغيّر بالاختبارات لتشتغل على الـ pipeline مش بس على جهازك؟

الاختبارات نفسها ما احتاجت تغيير، لأنو إعدادات Playwright بتستخدم العنوان http://localhost:8080 على جهازي وعلى الـ pipeline.
 التغييرات كانت بملف الـ workflow: تجهيز Java 25، تشغيل الـ backend بالخلفية بـ `mvn spring-boot:run`، حلقة انتظار لحد ما السيرفر يرد على بورت 8080،
 تشغيل `npm install`، وتنزيل Chromium لـ job الـ UI. كل من job الـ API وjob الـ UI بيشغّل backend لحالو، لأنو كل job على GitHub بيشتغل على جهاز نظيف منفصل.
 وكمان خليت الـ workflow يرفع تقرير Playwright HTML إذا فشل job الـ UI.

## 5. اختبار كان flaky أو فشل لسبب ما توقعتو. شو السبب؟

ما فشل اختبار بسبب خطأ بالكود، بس فشل job الـ api-tests على الـ pipeline بشكل غير متوقع. بعد ما رفعت commit "Add project report" على فرع add-report، والتغيير فيه كان بملف REPORT.md بس، فشل api-tests بعد حوالي دقيقتين، وبالتالي ما اشتغل ui-tests (ظهر Skipped). فتحت الـ log فلقيت رسائل من Maven فيها "429 Too Many Requests" لما كان بيحاول ينزّل metadata من Maven Central. يعني الموقع رفض الطلبات مؤقتاً بسبب كثرة الطلبات، فالـ backend ما اشتغل، وانتهت الخطوة بـ exit code 1.

بعد ما فتحت الـ Pull Request اشتغلت الـ checks من جديد ونجحت كلها (api-tests بـ 26 ثانية)، فعرفت إنو الفشل كان مؤقت وبسبب الشبكة وسيرفر المكتبات، مش بسبب الاختبارات ولا بسبب التقرير.

اللي تعلمته إنو الـ pipeline بيعتمد على خدمات خارجية، فممكن يفشل بدون ما نغيّر كود، وإنو لازم أقرأ الـ log أول قبل ما أعتبر إنو في خطأ بالاختبارات.