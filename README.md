## CS 122B Project 4
- # General
    - #### Team#: 
    lebronjames
    - #### Names: 
    Charles Ruffing, Steven Li
    - #### Project 5 Video Demo Link: 
    https://youtu.be/9o8sF3wWid0
    - #### Instruction of deployment:
LOAD BALANCER:<br />
http://3.139.82.200/Fablix/ <br />
MASTER: <br />
http://3.129.39.27:8080/Fablix/ <br />
SLAVE: <br />
http://3.144.100.219:8080/Fablix/ <br />
    - #### Collaborations and Work Distribution:
    Steven: Tasks 1,2 (frontend)
    Charles: Tasks 3,4 (backend)

- # Connection Pooling
    - #### Include the filename/path of all code/configuration files in GitHub of using JDBC Connection Pooling.
    We implemented JDBC Connection Pooling using Apache Tomcat’s built-in DataSource configuration. The configuration is defined in WebContent/META-INF/context.xml, where we declared a resource named jdbc/moviedb. All servlets use this pooled connection via JNDI lookup.
    - #### Explain how Connection Pooling is utilized in the Fabflix code.
    Prepared Statements:<br />

All servlets handling user input in our project utilize Prepared Statements to securely interact with the database. This includes adding new stars and movies (AddStarServlet, AddMovieServlet), browsing and searching functionalities (BrowseByGenreServlet, BrowseByTitleServlet, SearchServlet, FullTextSearchServlet, MovieSuggestion, SingleMovieServlet, SingleStarServlet), authentication (LoginServlet, DashboardLoginServlet), cart management (CartServlet), and payment processing (PaymentServlet). These Prepared Statements ensure SQL injection prevention and maintain consistent, secure query execution across the application.

 - #### Explain how Connection Pooling works with two backend SQL.
    Connection pooling is implemented on each Tomcat server using the context.xml file, where a pool of reusable database connections is defined using the <Resource> tag for jdbc/moviedb.
On the Master Tomcat (Instance 2), the pool is configured to connect to the Master MySQL server, which supports both read and write operations.
On the Slave Tomcat (Instance 3), the pool connects to the Slave MySQL server, which supports read-only operations.
- # Master/Slave
    - #### Include the filename/path of all code/configuration files in GitHub of routing queries to Master/Slave SQL.
    Both questions answered below
    - #### How read/write requests were routed to Master/Slave SQL?
    Each Tomcat instance contains a context.xml file (located at /var/lib/tomcat10/webapps/Fablix/META-INF/context.xml) that defines the jdbc/moviedb resource. On the Master server (Instance 2), this resource points to the Master MySQL instance, allowing both read and write operations. On the Slave server (Instance 3), it points to the Slave MySQL instance, which only handles read operations.
    The Apache load balancer, configured in /etc/apache2/sites-enabled/000-default.conf,            distributed incoming traffic across the Master and Slave servers using a sticky session         setup. Since both Tomcat instances can serve requests, read-heavy endpoints can be handled      by either Tomcat. Write operations are always forwarded to the Master database through the      Master Tomcat.
