# springboot-ldap-testcontainers

[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
[![Buy Me A Coffee](https://img.shields.io/badge/Buy%20Me%20A%20Coffee-ivan.franchin-FFDD00?logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/ivan.franchin)

The goal of this project is to create a simple [`Spring Boot`](https://docs.spring.io/spring-boot/index.html) REST API, named `simple-service`, and secure it using the `Spring Security LDAP` module. Additionally, [`Testcontainers`](https://testcontainers.com/) will be utilized for integration testing.

## Proof-of-Concepts & Articles

On [ivangfr.github.io](https://ivangfr.github.io), I have compiled my Proof-of-Concepts (PoCs) and articles. You can easily search for the technology you are interested in by using the filter. Who knows, perhaps I have already implemented a PoC or written an article about what you are looking for.

## Additional Readings

- \[**Medium**\] [**Implementing and Securing a Simple Spring Boot REST API with LDAP**](https://medium.com/@ivangfr/implementing-and-securing-a-simple-spring-boot-rest-api-with-ldap-7279528ef746)
- \[**Medium**\] [**Implementing and Securing a Spring Boot GraphQL API with LDAP**](https://medium.com/@ivangfr/implementing-and-securing-a-spring-boot-graphql-api-with-ldap-14fe574225e1)

## Project Overview

```mermaid
flowchart TB
    subgraph users ["Users"]
        HTTP["REST Clients"]
        Browser["Browser"]
    end

    subgraph simple-service ["simple-service:8080\n(Spring Boot)"]
        RestCtrl["SimpleServiceController\n/api/public, /api/private"]
        SwaggerUI["Swagger UI"]
    end

    subgraph openldap ["OpenLDAP"]
        db[("mycompany.com\nusers: bgates, sjobs, mcuban")]
        PhpLdapAdmin["phpLDAPadmin:6443"]
    end

    HTTP -->|"curl -u user:pass"| RestCtrl
    Browser -->|"accesses"| SwaggerUI
    SwaggerUI -->|"basic auth"| RestCtrl
    RestCtrl -->|"authenticates users\nvia Spring Security LDAP"| db
    Browser -->|"manages users\n(import LDIF)"| PhpLdapAdmin
    PhpLdapAdmin -->|"administers"| db
```

## Application

- ### simple-service

  `Spring Boot` Java Web application that exposes two endpoints:
   - `GET /api/public`: can be accessed by anyone, it is not secured;
   - `GET /api/private`: can only be accessed by users authenticated with valid LDAP credentials.

## Prerequisites

- [`Java 25`](https://www.oracle.com/java/technologies/downloads/#java25) or higher.
- A containerization tool (e.g., [`Docker`](https://www.docker.com), [`Podman`](https://podman.io), etc.)

## Start Environment

Open a terminal and inside the `springboot-ldap-testcontainers` root folder run:
```bash
docker compose up -d
```

## Import OpenLDAP Users

The `LDIF` file we will use, `simple-service/src/main/resources/ldap-mycompany-com.ldif`, contains a pre-defined structure for `mycompany.com`. Basically, it has 2 groups (`employees` and `clients`) and 3 users (`Bill Gates`, `Steve Jobs`, and `Mark Cuban`). Besides, it's defined that `Bill Gates` and `Mark Cuban` belong to the `employees` group, and `Steve Jobs` belongs to the `clients` group.
```text
Bill Gates > username: bgates, password: 123
Steve Jobs > username: sjobs, password: 123
Mark Cuban > username: mcuban, password: 123
```

There are two ways to import those users: by running a script or by using [`phpLDAPadmin`](https://github.com/leenooks/phpLDAPadmin).

### Import users by running a script

- In a terminal, make sure you are in the `springboot-ldap-testcontainers` root folder

- Run the following script
  ```bash
  ./import-openldap-users.sh
  ```
  
- Check users imported using [`ldapsearch`](https://linux.die.net/man/1/ldapsearch)
  ```bash
  ldapsearch -x -D "cn=admin,dc=mycompany,dc=com" \
    -w admin -H ldap://localhost:389 \
    -b "ou=users,dc=mycompany,dc=com" \
    -s sub "(uid=*)"
  ```

### Import users using phpLDAPadmin

- Open https://localhost:6443

- Login with the following credentials
  ```text
  Login DN: cn=admin,dc=mycompany,dc=com
  Password: admin
  ```

- Import the file `simple-service/src/main/resources/ldap-mycompany-com.ldif`

- You should see something like

  ![phpldapadmin](documentation/phpldapadmin.png)

## Run application with Maven

- In a terminal, make sure you are in the `springboot-ldap-testcontainers` root folder

- Run the following command to start `simple-service`
  ```bash
  ./mvnw clean spring-boot:run --projects simple-service
  ```

## Run application as Docker container

- In a terminal, make sure you are in the `springboot-ldap-testcontainers` root folder

- Build the Docker image
  - JVM
    ```bash
    ./build-docker-images.sh
    ```
  - Native
    ```bash
    ./build-docker-images.sh native
    ```

- Environment Variables

  | Environment Variable | Description                                             |
  |----------------------|---------------------------------------------------------|
  | `LDAP_HOST`          | Specify host of the `LDAP` to use (default `localhost`) |
  | `LDAP_PORT`          | Specify port of the `LDAP` to use (default `389`)       |

- Run the Docker container
  ```bash
  docker run --rm --name simple-service -p 8080:8080 \
    -e LDAP_HOST=openldap \
    --network springboot-ldap-testcontainers_default \
    ivanfranchin/simple-service:1.0.0
  ```

## Testing using curl

1. Open a terminal

2. Call the endpoint `/api/public`
   ```bash
   curl -i localhost:8080/api/public
   ```

   It should return
   ```text
   HTTP/1.1 200
   It is public.
   ```

3. Try to call the endpoint `/api/private` without credentials
   ```bash
   curl -i localhost:8080/api/private
   ```
   
   It should return
   ```text
   HTTP/1.1 401
   ```

4. Call the endpoint `/api/private` again. This time providing `username` and `password`
   ```bash
   curl -i -u bgates:123 localhost:8080/api/private
   ```
   
   It should return
   ```text
   HTTP/1.1 200
   bgates, it is private.
   ```

5. Call the endpoint `/api/private` providing an invalid password
   ```bash
   curl -i -u bgates:124 localhost:8080/api/private
   ```
   
   It should return
   ```text
   HTTP/1.1 401
   ```

6. Call the endpoint `/api/private` providing a non-existing user
   ```bash
   curl -i -u cslim:123 localhost:8080/api/private
   ```
   
   It should return
   ```text
   HTTP/1.1 401
   ```

## Testing using Swagger

1. Open http://localhost:8080/swagger-ui.html

   ![swagger](documentation/simple-service-swagger.png)

2. Click `GET /api/public` to open it; then, click the `Try it out` button and, finally, the `Execute` button.

   It should return
   ```text
   Code: 200
   Response Body: It is public.
   ```

3. Click the `Authorize` button (the green and white one, located in the top-right corner of the page)

4. In the form that opens, provide the `Bill Gates` credentials, i.e., username `bgates` and password `123`. Then, click the `Authorize` button and, to finalize, the `Close` button

5. Click `GET /api/private` to open it; then click the `Try it out` button and, finally, the `Execute` button.

   It should return
   ```text
   Code: 200
   Response Body: bgates, it is private.
   ```

## Shutdown

- To stop the `simple-service` application, go to the terminal where it is running and press `Ctrl+C`
- To stop and remove Compose containers, network, and volumes, open a terminal in the `springboot-ldap-testcontainers` root folder and run the following command
  ```bash
  docker compose down -v
  ```

## Running Test Cases

- In a terminal, make sure you are inside the `springboot-ldap-testcontainers` root folder

- Run the command below to start the **Unit Tests**
  ```bash
  ./mvnw clean test --projects simple-service
  ```

- Run the command below to start the **Unit** and **Integration Tests**
  > **Note**: `Testcontainers` will start the `OpenLDAP` Docker container automatically before some tests begin and will shut it down when the tests finish.
  ```bash
  ./mvnw clean verify --projects simple-service
  ```

## Cleanup

To remove the Docker image created by this project, go to a terminal and, inside the `springboot-ldap-testcontainers` root folder, run the following script
```bash
./remove-docker-images.sh
```

## Code Formatting

Uses [Spotless Maven Plugin](https://github.com/diffplug/spotless/tree/main/plugin-maven) + [Google Java Format](https://github.com/google/google-java-format) for automated formatting.

- **Check formatting:**

  ```bash
  ./mvnw spotless:check
  ```

- **Auto-fix formatting:**

  ```bash
  ./mvnw spotless:apply
  ```

Formatting is enforced automatically during `./mvnw test`.

## How to optimize PNG screenshots in documentation folder

\[**Medium**\]: [**How I Reduce GIF and Screenshot Sizes for My Technical Articles on macOS**](https://medium.com/itnext/how-i-reduce-gif-and-screenshot-sizes-for-my-technical-articles-on-macos-7fea331afc68)

## Support

If you find this useful, consider buying me a coffee:

<a href="https://buymeacoffee.com/ivan.franchin"><img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" alt="Buy Me A Coffee" height="50"></a>

## License

This project is licensed under the [MIT License](./LICENSE).
