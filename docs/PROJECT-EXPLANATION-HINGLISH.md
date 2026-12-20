# PROJECT EXPLANATION HINGLISH

## Simple idea
Office mein kisi ka VPN band ho gaya. Employee ticket banata hai. Browser React form se data Spring Boot ko bhejta hai. Server login aur role check karta hai. PostgreSQL ticket ko save karta hai. Employee ko sirf apne tickets dikhte hain.

## Code ka flow
1. Auth.java password ko BCrypt se check karta hai. Access token thodi der ke liye hai. Refresh cookie se naya token milta hai.
2. Desk.create impact aur urgency se priority nikalta hai. Request UUID dobara aaya toh wahi ticket milta hai.
3. Automation.route department, availability aur workload check karta hai. Rules.choose skill ko sabse zyada importance deta hai.
4. Agar do requests ek version ke saath aayi toh pehli update version badha degi. Dusri request ko 409 milega. Isse purana data nayi update ko overwrite nahi karta.
5. SLA ka matlab hai problem solve karne ki time limit. Scheduler 75%, 90% aur 100% par event banata hai. Unique key duplicate alert rokta hai.
6. VPN ke similar titles ko words mein tod kar compare karte hain. Paanch alag reporters milne par admin ko suspected incident dikhta hai. Admin verify karke sab linked tickets resolve kar sakta hai.
7. Notification aur outbox ek transaction mein bante hain. RabbitMQ message ko worker tak pahunchata hai. Local email Mailpit mein dikhta hai.

## Interview tip
Pehle problem batao, phir code ka example do. Agar interviewer scale pooche, report mein jo actual local test hua hai wahi bolo. Synthetic traffic ko real company users mat bolo. Query ki speed aur poori application ki speed alag measurements hain.


## Stress test interview answer
Maine alag local database mein 1,00,040 synthetic tickets use kiye. 500 virtual users ke test mein har user ne login karke queue, details, dashboard aur articles read kiye. Har request ke baad thoda wait tha. Paanch minute ke run mein average 424.12 requests per second tha. p95 8.61 ms ka matlab hai lagbhag 95% HTTP requests itne time mein complete hui. Ye real customers ya 500 concurrent writes ka number nahi hai. Write workflow ka test alag se paanch users par kiya tha.

Agar interviewer pooche ki 500-user test ka p95 100-user test se kam kyun hai, toh ek clear reason assume mat karo. Dono runs alag time, background activity aur settings ke saath hue the. Optimization explain karne ke liye controlled PostgreSQL aur Redis comparisons use karo.


## Revision 4

Ek hi open ticket do eligible engineers ko dikh sakta hai. Pehle successful claim ke baad doosre ko queue refresh karni hoti hai. Admin outage ke linked tickets page-wise dekh kar root cause likhta hai. Beech mein naya ticket jud jaaye to dobara review karna padta hai.
